package com.example.offbyone.core.judge

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
data class JudgeCaseInput(
    val stdin: String,
    val expectedStdout: String = "",
    val hidden: Boolean = false
)

@Serializable
data class JudgeRequestPayload(
    val mode: String = "solution", // "solution" or "script"
    val isCustom: Boolean = false,
    val code: String,
    val cases: List<JudgeCaseInput>
)

@Immutable
@Serializable
data class JudgeCaseResult(
    val index: Int = 0,
    val hidden: Boolean = false,
    val passed: Boolean = false,
    val verdict: String = "",
    val actualOutput: String = "",
    val expectedOutput: String = "",
    val stdout: String = "",
    val error: String = "",
    val runtimeMs: Long = 0L
)

@Immutable
@Serializable
data class JudgeResult(
    val verdict: String = "RE", // AC, WA, RE, CE, TLE, RUN
    val passed: Int = 0,
    val total: Int = 0,
    val runtimeMs: Long = 0L,
    val error: String = "",
    val results: List<JudgeCaseResult> = emptyList(),
    val timedOutCaseIndex: Int? = null
)
