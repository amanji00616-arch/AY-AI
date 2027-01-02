package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.local.ApiProviderEntity
import com.example.data.local.MessageEntity

data class AttachedPayload(
    val name: String,
    val mimeType: String,
    val isImage: Boolean,
    val isPdf: Boolean,
    val bitmap: Bitmap? = null,
    val rawBytes: ByteArray? = null,
    val extractedText: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AttachedPayload) return false
        return name == other.name && mimeType == other.mimeType && isImage == other.isImage &&
            isPdf == other.isPdf && extractedText == other.extractedText
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + isImage.hashCode()
        result = 31 * result + isPdf.hashCode()
        result = 31 * result + (extractedText?.hashCode() ?: 0)
        return result
    }
}

sealed interface AiStreamEvent {
    data class Delta(val accumulatedText: String, val modelUsed: String) : AiStreamEvent
    data class Completed(val fullText: String, val modelUsed: String) : AiStreamEvent
}

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long
)

data class ImageGenResult(
    val bitmap: Bitmap,
    val modelUsed: String
)

data class ChatCompletionRequest(
    val provider: ApiProviderEntity,
    val systemPrompt: String,
    val history: List<MessageEntity>,
    val userPrompt: String,
    val attachment: AttachedPayload? = null,
    val webContextBlock: String = ""
)

enum class ImageStudioErrorType {
    INVALID_API_KEY,
    UNSUPPORTED_MODEL,
    INSUFFICIENT_QUOTA,
    NETWORK_ERROR,
    EDIT_FAILED,
    CAMERA_PERMISSION_DENIED,
    GENERATION_FAILED
}

class ImageStudioException(
    val errorType: ImageStudioErrorType,
    override val message: String,
    val isZeroQuota: Boolean = false,
    val isRetryable: Boolean = !isZeroQuota && errorType != ImageStudioErrorType.INVALID_API_KEY &&
        errorType != ImageStudioErrorType.UNSUPPORTED_MODEL &&
        errorType != ImageStudioErrorType.CAMERA_PERMISSION_DENIED,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

/**
 * Identifies well-known text-only model IDs so Image Studio never misleads users by attempting
 * to generate/edit images against a non-image model.
 */
fun isLikelyTextOnlyImageModel(modelId: String): Boolean {
    val m = modelId.trim().lowercase()
    if (m.isBlank()) return true
    if ("image" in m || "imagen" in m || "banana" in m || "dall-e" in m || "flux" in m || "sdxl" in m || "stable-diffusion" in m) {
        return false
    }
    return m.startsWith("gemini-4") ||
        m.startsWith("gemini-3.5") ||
        m.startsWith("gemini-3.8") ||
        m.startsWith("gemini-2.5") ||
        m.startsWith("gemini-2.0") ||
        m.startsWith("gemini-1.5") ||
        m.startsWith("gpt-4") ||
        m.startsWith("gpt-3.5") ||
        m.startsWith("o1") ||
        m.startsWith("o3") ||
        m.startsWith("llama") ||
        m.startsWith("claude") ||
        m.startsWith("mistral") ||
        m.startsWith("deepseek")
}

fun isZeroQuotaError(rawMessage: String?): Boolean {
    val msg = rawMessage.orEmpty().lowercase()
    if (msg.isBlank()) return false
    val hasExplicitZeroLimit = "limit: 0" in msg ||
        "limit=0" in msg ||
        "limit is 0" in msg ||
        "limit of 0" in msg ||
        "quota limit of 0" in msg ||
        "zero quota" in msg ||
        "generate_content_free_tier" in msg
    val hasFreeTierQuota = ("free tier" in msg || "free_tier" in msg) &&
        ("quota" in msg || "limit" in msg || "0" in msg)
    val hasBillingRequired = ("resource_exhausted" in msg || "quota" in msg) &&
        ("billing" in msg || "blaze" in msg || "enable billing" in msg || "quota exceeded for metric" in msg)
    return hasExplicitZeroLimit || hasFreeTierQuota || hasBillingRequired
}

fun classifyImageError(
    rawMessage: String?,
    httpCode: Int? = null,
    isEdit: Boolean = false
): ImageStudioErrorType {
    val msg = rawMessage.orEmpty().lowercase()
    return when {
        httpCode == 401 || "invalid api key" in msg || "api_key_invalid" in msg || "api key not valid" in msg || "unauthorized" in msg ->
            ImageStudioErrorType.INVALID_API_KEY
        httpCode == 429 || "quota" in msg || "billing" in msg || "blaze" in msg || "rate limit" in msg || "resource_exhausted" in msg || "insufficient" in msg ->
            ImageStudioErrorType.INSUFFICIENT_QUOTA
        httpCode == 404 || "not supported" in msg || "unsupported" in msg || "does not support" in msg || "text-only" in msg || "modality" in msg || ("model" in msg && "not found" in msg) ->
            ImageStudioErrorType.UNSUPPORTED_MODEL
        "unknownhost" in msg || "unable to resolve host" in msg || "timeout" in msg || "timed out" in msg || "network" in msg || "connection" in msg || "socket" in msg || "offline" in msg ->
            ImageStudioErrorType.NETWORK_ERROR
        httpCode == 403 && ("api key" in msg || "key" in msg) ->
            ImageStudioErrorType.INVALID_API_KEY
        isEdit -> ImageStudioErrorType.EDIT_FAILED
        else -> ImageStudioErrorType.GENERATION_FAILED
    }
}

