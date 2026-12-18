package com.example.offbyone.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.Response

@Serializable
data class ApiEnvelopeDto<T>(
    val ok: Boolean = false,
    val meta: ApiMetaDto? = null,
    val data: T? = null,
    val error: ApiErrorDto? = null
)

@Serializable
data class ApiMetaDto(
    val version: String = "",
    val count: Int = 0,
    @SerialName("generated_ms") val generatedMs: Double? = null
)

@Serializable
data class ApiErrorDto(
    val code: String = "",
    val message: String = ""
)

class ApiException(
    val code: String,
    override val message: String,
    val httpStatus: Int? = null
) : RuntimeException(message)

fun <T> Response<ApiEnvelopeDto<T>>.unwrapOrThrow(json: Json): T {
    if (isSuccessful) {
        val envelope = body()
            ?: throw ApiException(
                code = "EMPTY_RESPONSE",
                message = "Server returned an empty response (HTTP ${code()})",
                httpStatus = code()
            )
        if (!envelope.ok) {
            val code = envelope.error?.code?.takeIf { it.isNotBlank() } ?: "API_ERROR"
            val msg = envelope.error?.message?.takeIf { it.isNotBlank() }
                ?: "API request failed (HTTP ${code()})"
            throw ApiException(code = code, message = msg, httpStatus = code())
        }
        return envelope.data ?: throw ApiException(
            code = "NULL_DATA",
            message = "Server returned ok=true with missing data",
            httpStatus = code()
        )
    }

    val rawError = runCatching { errorBody()?.string() }.getOrNull()
    if (!rawError.isNullOrBlank()) {
        val parsed = runCatching {
            json.decodeFromString<ApiEnvelopeDto<JsonElement>>(rawError)
        }.getOrNull()
        val errCode = parsed?.error?.code?.takeIf { it.isNotBlank() }
        val errMsg = parsed?.error?.message?.takeIf { it.isNotBlank() }
        if (errCode != null || errMsg != null) {
            throw ApiException(
                code = errCode ?: "HTTP_${code()}",
                message = errMsg ?: "HTTP ${code()} ${message()}".trim(),
                httpStatus = code()
            )
        }
    }

    throw ApiException(
        code = "HTTP_${code()}",
        message = "HTTP ${code()} ${message()}".trim(),
        httpStatus = code()
    )
}
