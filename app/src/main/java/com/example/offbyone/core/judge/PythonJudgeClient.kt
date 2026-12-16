package com.example.offbyone.core.judge

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class PythonJudgeClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val executionMutex = Mutex()
    private val bindMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var service: IPythonRunnerService? = null

    @Volatile
    private var binder: IBinder? = null

    @Volatile
    private var serviceConnection: ServiceConnection? = null

    @Volatile
    private var runnerPid: Int = -1

    @Volatile
    private var deathRecipient: IBinder.DeathRecipient? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var activeDeathHandler: (() -> Unit)? = null

    suspend fun warmup(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val svc = ensureBoundAndReady()
            svc.pid > 0
        }.getOrDefault(false)
    }

    suspend fun execute(
        code: String,
        cases: List<JudgeCaseInput>,
        isCustom: Boolean = false,
        mode: String = "solution",
        perCaseTimeoutMs: Long = DEFAULT_CASE_TIMEOUT_MS,
        totalTimeoutMs: Long = DEFAULT_SUBMISSION_TIMEOUT_MS,
        onCaseProgress: (Int, Int) -> Unit = { _, _ -> }
    ): JudgeResult = executionMutex.withLock {
        withContext(Dispatchers.IO) {
            val reqFile = File.createTempFile("judge_req_", ".json", context.cacheDir)
            val respFile = File.createTempFile("judge_resp_", ".json", context.cacheDir)
            try {
                val payload = JudgeRequestPayload(
                    mode = mode,
                    isCustom = isCustom,
                    code = code,
                    cases = cases
                )
                reqFile.writeText(json.encodeToString(payload))

                val svc = ensureBoundAndReady()
                val pidAtStart = runCatching { svc.pid }.getOrDefault(runnerPid)
                if (pidAtStart > 0) runnerPid = pidAtStart

                val readySignal = CompletableDeferred<Unit>()
                val finishedSignal = CompletableDeferred<Int>()
                val crashedSignal = CompletableDeferred<Unit>()
                val currentCaseIndex = AtomicInteger(0)
                val lastCaseStartNanos = AtomicLong(0L)
                val intentionalKill = AtomicBoolean(false)

                activeDeathHandler = {
                    if (!intentionalKill.get()) {
                        crashedSignal.complete(Unit)
                    }
                }

                val callback = object : IPythonRunnerCallback.Stub() {
                    override fun onReady(pid: Int) {
                        if (pid > 0) runnerPid = pid
                        lastCaseStartNanos.set(System.nanoTime())
                        readySignal.complete(Unit)
                    }

                    override fun onCaseStarted(caseIndex: Int, totalCases: Int) {
                        currentCaseIndex.set(caseIndex)
                        lastCaseStartNanos.set(System.nanoTime())
                        onCaseProgress(caseIndex, totalCases)
                    }

                    override fun onFinished(statusCode: Int) {
                        finishedSignal.complete(statusCode)
                    }
                }

                val reqPfd = ParcelFileDescriptor.open(reqFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val respPfd = ParcelFileDescriptor.open(
                    respFile,
                    ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_TRUNCATE or
                        ParcelFileDescriptor.MODE_READ_WRITE
                )

                try {
                    svc.execute(reqPfd, respPfd, callback)
                } finally {
                    runCatching { reqPfd.close() }
                    runCatching { respPfd.close() }
                }

                // Wait for runner ready before starting execution timers
                val readyOk = withTimeoutOrNull(WARMUP_TIMEOUT_MS) {
                    readySignal.await()
                    true
                } ?: false

                if (!readyOk) {
                    intentionalKill.set(true)
                    killAndUnbind()
                    return@withContext JudgeResult(
                        verdict = "RE",
                        passed = 0,
                        total = cases.size,
                        error = "Python runner failed to become ready in time."
                    )
                }

                // Start timing AFTER ready is reported
                val executionStartMs = System.currentTimeMillis()
                val resultDeferred = CompletableDeferred<JudgeResult>()

                val watchdogJob: Job = scope.launch {
                    while (!resultDeferred.isCompleted) {
                        if (crashedSignal.isCompleted) {
                            unbindOnly()
                            resultDeferred.complete(
                                JudgeResult(
                                    verdict = "RE",
                                    passed = 0,
                                    total = cases.size,
                                    runtimeMs = System.currentTimeMillis() - executionStartMs,
                                    error = "Python runner process crashed unexpectedly."
                                )
                            )
                            return@launch
                        }
                        if (finishedSignal.isCompleted) {
                            val raw = runCatching { respFile.readText() }.getOrDefault("")
                            val parsed = runCatching {
                                json.decodeFromString<JudgeResult>(raw)
                            }.getOrElse { err ->
                                JudgeResult(
                                    verdict = "RE",
                                    passed = 0,
                                    total = cases.size,
                                    runtimeMs = System.currentTimeMillis() - executionStartMs,
                                    error = "Invalid runner response: ${err.message}"
                                )
                            }
                            resultDeferred.complete(parsed)
                            return@launch
                        }

                        val nowMs = System.currentTimeMillis()
                        val totalElapsed = nowMs - executionStartMs
                        val caseStartNs = lastCaseStartNanos.get()
                        val caseElapsedMs = if (caseStartNs > 0L) {
                            (System.nanoTime() - caseStartNs) / 1_000_000L
                        } else {
                            totalElapsed
                        }

                        if (caseElapsedMs >= perCaseTimeoutMs || totalElapsed >= totalTimeoutMs) {
                            val failingIdx = currentCaseIndex.get()
                            intentionalKill.set(true)
                            killAndUnbind()
                            val reason = if (caseElapsedMs >= perCaseTimeoutMs) {
                                "Time Limit Exceeded on case #${failingIdx + 1} (${perCaseTimeoutMs}ms limit)."
                            } else {
                                "Submission Time Limit Exceeded (${totalTimeoutMs}ms limit)."
                            }
                            resultDeferred.complete(
                                JudgeResult(
                                    verdict = "TLE",
                                    passed = 0,
                                    total = cases.size,
                                    runtimeMs = totalElapsed,
                                    error = reason,
                                    timedOutCaseIndex = failingIdx
                                )
                            )
                            return@launch
                        }
                        delay(40L)
                    }
                }

                try {
                    resultDeferred.await()
                } finally {
                    activeDeathHandler = null
                    watchdogJob.cancel()
                }
            } catch (t: Throwable) {
                unbindOnly()
                JudgeResult(
                    verdict = "RE",
                    passed = 0,
                    total = cases.size,
                    error = t.message ?: "Runner execution failed"
                )
            } finally {
                reqFile.delete()
                respFile.delete()
            }
        }
    }

    private suspend fun ensureBoundAndReady(): IPythonRunnerService = bindMutex.withLock {
        val existing = service
        val existingBinder = binder
        if (existing != null && existingBinder != null && existingBinder.isBinderAlive && isReady) {
            return@withLock existing
        }

        var lastError: Throwable? = null
        repeat(3) { attempt ->
            try {
                return@withLock bindAndWarmupOnce()
            } catch (t: Throwable) {
                lastError = t
                killAndUnbind()
                if (attempt < 2) {
                    delay(150L)
                }
            }
        }
        throw lastError ?: IllegalStateException("Failed to bind PythonRunnerService")
    }

    private suspend fun bindAndWarmupOnce(): IPythonRunnerService {
        unbindOnly()

        val connectedDeferred = CompletableDeferred<IPythonRunnerService>()
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, iBinder: IBinder?) {
                if (iBinder == null) {
                    connectedDeferred.completeExceptionally(IllegalStateException("Null binder"))
                    return
                }
                val stub = IPythonRunnerService.Stub.asInterface(iBinder)
                val recipient = IBinder.DeathRecipient {
                    isReady = false
                    service = null
                    binder = null
                    activeDeathHandler?.invoke()
                }
                runCatching { iBinder.linkToDeath(recipient, 0) }
                deathRecipient = recipient
                binder = iBinder
                service = stub
                runnerPid = runCatching { stub.pid }.getOrDefault(-1)
                if (!connectedDeferred.isCompleted) {
                    connectedDeferred.complete(stub)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                isReady = false
                service = null
                binder = null
                if (!connectedDeferred.isCompleted) {
                    connectedDeferred.completeExceptionally(IllegalStateException("Service disconnected during bind"))
                }
                activeDeathHandler?.invoke()
            }
        }

        serviceConnection = conn
        val intent = Intent(context, PythonRunnerService::class.java)
        val bound = context.bindService(intent, conn, Context.BIND_AUTO_CREATE)
        if (!bound) {
            serviceConnection = null
            throw IllegalStateException("Failed to bind PythonRunnerService")
        }

        val svc = withTimeoutOrNull(WARMUP_TIMEOUT_MS) {
            connectedDeferred.await()
        } ?: run {
            unbindOnly()
            throw IllegalStateException("Timed out binding PythonRunnerService")
        }

        val readyDeferred = CompletableDeferred<Unit>()
        svc.warmup(object : IPythonRunnerCallback.Stub() {
            override fun onReady(pid: Int) {
                if (pid > 0) runnerPid = pid
                isReady = true
                readyDeferred.complete(Unit)
            }

            override fun onCaseStarted(caseIndex: Int, totalCases: Int) = Unit

            override fun onFinished(statusCode: Int) {
                if (statusCode != 0 && !readyDeferred.isCompleted) {
                    readyDeferred.completeExceptionally(IllegalStateException("Python warmup failed"))
                }
            }
        })

        withTimeoutOrNull(WARMUP_TIMEOUT_MS) {
            readyDeferred.await()
        } ?: run {
            killAndUnbind()
            throw IllegalStateException("Timed out warming up Python runtime")
        }

        return svc
    }

    private fun killAndUnbind() {
        val pidToKill = runnerPid
        unbindOnly()
        if (pidToKill > 0 && pidToKill != Process.myPid()) {
            runCatching { Process.killProcess(pidToKill) }
        }
        runnerPid = -1
    }

    private fun unbindOnly() {
        isReady = false
        val b = binder
        val r = deathRecipient
        if (b != null && r != null) {
            runCatching { b.unlinkToDeath(r, 0) }
        }
        deathRecipient = null
        binder = null
        service = null
        val conn = serviceConnection
        serviceConnection = null
        if (conn != null) {
            runCatching { context.unbindService(conn) }
        }
    }

    companion object {
        const val DEFAULT_CASE_TIMEOUT_MS = 3_000L
        const val DEFAULT_SUBMISSION_TIMEOUT_MS = 30_000L
        private const val WARMUP_TIMEOUT_MS = 15_000L
    }
}
