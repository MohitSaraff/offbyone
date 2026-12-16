package com.example.offbyone.core.judge

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.Process
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors

class PythonRunnerService : Service() {

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var judgeModule: PyObject? = null

    private val binder = object : IPythonRunnerService.Stub() {
        override fun getPid(): Int = Process.myPid()

        override fun warmup(callback: IPythonRunnerCallback?) {
            executor.execute {
                try {
                    ensurePythonStarted()
                    callback?.onReady(Process.myPid())
                } catch (t: Throwable) {
                    callback?.onFinished(-1)
                }
            }
        }

        override fun execute(
            requestFd: ParcelFileDescriptor?,
            responseFd: ParcelFileDescriptor?,
            callback: IPythonRunnerCallback?
        ) {
            executor.execute {
                var statusCode = 0
                try {
                    ensurePythonStarted()
                    callback?.onReady(Process.myPid())

                    val requestJson = requestFd?.use { pfd ->
                        FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }
                    } ?: throw IllegalArgumentException("Missing request descriptor")

                    val caseCallback = CaseProgressCallback(callback)
                    val module = judgeModule ?: throw IllegalStateException("judge module not loaded")
                    val resultJson = module.callAttr("execute_judge", requestJson, caseCallback).toString()

                    responseFd?.use { pfd ->
                        FileOutputStream(pfd.fileDescriptor).bufferedWriter().use { writer ->
                            writer.write(resultJson)
                            writer.flush()
                        }
                    } ?: throw IllegalArgumentException("Missing response descriptor")
                } catch (t: Throwable) {
                    statusCode = -1
                    runCatching {
                        responseFd?.use { pfd ->
                            val errorPayload = """{"verdict":"RE","passed":0,"total":0,"runtimeMs":0,"error":${org.json.JSONObject.quote(t.stackTraceToString())},"results":[]}"""
                            FileOutputStream(pfd.fileDescriptor).bufferedWriter().use { writer ->
                                writer.write(errorPayload)
                                writer.flush()
                            }
                        }
                    }
                } finally {
                    runCatching { callback?.onFinished(statusCode) }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    @Synchronized
    private fun ensurePythonStarted() {
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(applicationContext))
        }
        if (judgeModule == null) {
            judgeModule = Python.getInstance().getModule("judge")
        }
    }

    class CaseProgressCallback(
        private val callback: IPythonRunnerCallback?
    ) {
        @Suppress("unused")
        fun onCaseStarted(caseIndex: Int, totalCases: Int) {
            runCatching {
                callback?.onCaseStarted(caseIndex, totalCases)
            }
        }
    }
}
