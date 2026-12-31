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
