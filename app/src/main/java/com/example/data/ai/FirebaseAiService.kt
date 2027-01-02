package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.core.ensureFirebaseInitialized
import com.example.core.lastFirebaseInitError
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

class FirebaseAiService(
    private val context: Context? = null
) {
    companion object {
        private const val TAG = "FirebaseAiService"
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        const val ALT_FLASH_MODEL = "gemini-3.8-flash"
        const val DEFAULT_IMAGE_MODEL = "gemini-nano-banana-2.1"

        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val IMAGE_TIMEOUT_MS = 60_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private fun requireFirebaseReady() {
        val ready = if (context != null) {
            ensureFirebaseInitialized(context)
        } else {
            try {
                FirebaseApp.getInstance()
                true
            } catch (_: IllegalStateException) {
                false
            }
        }
        if (!ready) {
            val detail = lastFirebaseInitError
                ?: "Built-in Gemini is unavailable because FirebaseApp is not initialized in this APK. Include app/google-services.json when building, or switch to your own API key in API Management."
            throw IllegalStateException(detail)
        }
    }

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel {
        requireFirebaseReady()
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = if (systemPrompt.isNotBlank()) {
                content { text(systemPrompt) }
            } else {
                null
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun resolvePrimaryModel(requestedModel: String): Pair<String, ThinkingLevel> {
        return when (requestedModel.trim()) {
            FALLBACK_MODEL -> FALLBACK_MODEL to ThinkingLevel.MINIMAL
            ALT_FLASH_MODEL -> ALT_FLASH_MODEL to ThinkingLevel.LOW
            else -> PRIMARY_MODEL to ThinkingLevel.LOW
        }
    }

    private fun buildHistoryContents(history: List<MessageEntity>): List<Content> {
        val recent = history.filter { !it.isError && it.text.isNotBlank() }.takeLast(24)
        val result = mutableListOf<Content>()
        for (msg in recent) {
            val role = if (msg.role == MessageRole.USER.raw) "user" else "model"
            result.add(content(role) { text(msg.text) })
        }
        return result
    }

    private fun buildUserContent(request: ChatCompletionRequest): Content {
        val combinedPrompt = buildString {
            if (request.webContextBlock.isNotBlank()) {
                append(request.webContextBlock)
                append("\n\n")
            }
            val att = request.attachment
            if (att != null && !att.isImage && !att.isPdf && !att.extractedText.isNullOrBlank()) {
                append("Attached file: ${att.name}\n```\n")
                append(att.extractedText.take(28_000))
                append("\n```\n\n")
            }
            append(request.userPrompt)
        }

        return content("user") {
            val att = request.attachment
            if (att != null && att.isImage && att.bitmap != null) {
                image(att.bitmap)
            } else if (att != null && att.isPdf && att.rawBytes != null && att.rawBytes.isNotEmpty()) {
                inlineData(att.rawBytes, "application/pdf")
            }
            text(combinedPrompt)
        }
    }

    fun streamChat(request: ChatCompletionRequest): Flow<AiStreamEvent> = flow {
        val (primaryName, primaryLevel) = resolvePrimaryModel(request.provider.modelId)
        val primaryModel = buildTextModel(primaryName, primaryLevel, request.systemPrompt)
        val fallbackModel = if (primaryName == FALLBACK_MODEL) {
            primaryModel
        } else {
            buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, request.systemPrompt)
        }

        val historyContents = buildHistoryContents(request.history)
        val userContent = buildUserContent(request)

        suspend fun runStream(model: GenerativeModel, usedName: String): String {
            val chat = model.startChat(history = historyContents)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(AiStreamEvent.Delta(buffer.toString(), usedName))
                }
            }
            return buffer.toString()
        }

        var usedModel = primaryName
        val finalText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                runStream(primaryModel, primaryName)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (primaryName == FALLBACK_MODEL) throw e
            Log.w(TAG, "Primary model $primaryName timed out; falling back to $FALLBACK_MODEL", e)
            usedModel = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) {
                runStream(fallbackModel, FALLBACK_MODEL)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (primaryName == FALLBACK_MODEL || !isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $primaryName hit transient error; falling back to $FALLBACK_MODEL", e)
            usedModel = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) {
                runStream(fallbackModel, FALLBACK_MODEL)
            }
        }

        if (finalText.isBlank()) {
            throw IllegalStateException("The model returned an empty response. Please try again.")
        }
        emit(AiStreamEvent.Completed(finalText, usedModel))
    }

    suspend fun testConnection(modelId: String): ConnectionTestResult {
        val start = System.currentTimeMillis()
        return try {
            val (name, level) = resolvePrimaryModel(modelId)
            val model = buildTextModel(name, level, "Reply with OK only.")
            val response = withTimeout(20_000L) {
                model.generateContent("Ping")
            }
            val elapsed = System.currentTimeMillis() - start
            val text = response.text?.trim().orEmpty()
            if (text.isNotEmpty()) {
                ConnectionTestResult(
                    success = true,
                    message = "Connected to $name (${elapsed}ms)",
                    latencyMs = elapsed
                )
            } else {
                ConnectionTestResult(
                    success = false,
                    message = "Connected, but received empty text from $name.",
                    latencyMs = elapsed
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI connection test failed", e)
            val elapsed = System.currentTimeMillis() - start
            ConnectionTestResult(
                success = false,
                message = e.localizedMessage ?: "Firebase AI connection failed.",
                latencyMs = elapsed
            )
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        modelId: String,
        inputBitmap: Bitmap? = null
    ): ImageGenResult {
        val isEdit = inputBitmap != null
        try {
            requireFirebaseReady()
        } catch (e: Exception) {
            throw ImageStudioException(
                errorType = ImageStudioErrorType.INVALID_API_KEY,
                message = e.localizedMessage
                    ?: "Built-in Gemini is not initialized on this device. Check API Settings to configure a valid provider.",
                cause = e
            )
        }

        val rawModel = modelId.trim()
        val resolvedModel = when {
            rawModel.isBlank() || rawModel.equals("gemini-3.1-flash-image", ignoreCase = true) -> DEFAULT_IMAGE_MODEL
            else -> rawModel
        }
        if (isLikelyTextOnlyImageModel(resolvedModel)) {
            throw ImageStudioException(
                errorType = ImageStudioErrorType.UNSUPPORTED_MODEL,
                message = "\"$resolvedModel\" is a text-only model and cannot generate or edit images. Use $DEFAULT_IMAGE_MODEL or another image model in API Settings."
            )
        }

        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = resolvedModel,
            generationConfig = config
        )

        val effectivePrompt = if (inputBitmap != null) {
            "Edit the provided photo according to this instruction while preserving the original subject, identity, and composition unless changes are requested: $prompt"
        } else {
            prompt
        }

        val response = try {
            withTimeout(IMAGE_TIMEOUT_MS) {
                if (inputBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(inputBitmap)
                            text(effectivePrompt)
                        }
                    )
                } else {
                    imageModel.generateContent(effectivePrompt)
                }
            }
        } catch (e: TimeoutCancellationException) {
            throw ImageStudioException(
                errorType = ImageStudioErrorType.NETWORK_ERROR,
                message = "Image request timed out after 60 seconds. Check your internet connection and tap Try Again.",
                cause = e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            val zeroQuota = isZeroQuotaError(e.message)
            val detail = if (zeroQuota) {
                "Quota unavailable for $resolvedModel: the provider reported a Free Tier quota limit of 0. Retrying will not resolve this until billing/quota is enabled on your Firebase project (Blaze plan) or you switch to another compatible image provider in API Settings."
            } else {
                "Quota exceeded for $resolvedModel. Firebase image generation requires the Blaze billing plan with available quota, or you can configure another compatible provider in API Settings."
            }
            throw ImageStudioException(
                errorType = ImageStudioErrorType.INSUFFICIENT_QUOTA,
                message = detail,
                isZeroQuota = zeroQuota,
                isRetryable = false,
                cause = e
            )
        } catch (e: Exception) {
            val type = classifyImageError(e.message, isEdit = isEdit)
            val zeroQuota = type == ImageStudioErrorType.INSUFFICIENT_QUOTA && isZeroQuotaError(e.message)
            val detail = when (type) {
                ImageStudioErrorType.INSUFFICIENT_QUOTA ->
                    if (zeroQuota) {
                        "Quota unavailable for $resolvedModel: the provider reported a Free Tier quota limit of 0. Retrying will not add quota — enable Blaze billing on Firebase or configure another compatible image provider in API Settings."
                    } else {
                        "Insufficient quota or billing not enabled for $resolvedModel. Enable the Blaze plan on Firebase or configure another compatible image provider in API Settings."
                    }
                ImageStudioErrorType.UNSUPPORTED_MODEL ->
                    "Model \"$resolvedModel\" is unavailable or does not support image ${if (isEdit) "editing" else "generation"}. Switch to $DEFAULT_IMAGE_MODEL in API Settings."
                ImageStudioErrorType.INVALID_API_KEY ->
                    "Authentication failed for Built-in Gemini. Verify Firebase App Check or configure your own API key in API Settings."
                ImageStudioErrorType.NETWORK_ERROR ->
                    "Network connection failed while contacting $resolvedModel. Check your internet connection and tap Try Again."
                else -> e.localizedMessage ?: "Image ${if (isEdit) "editing" else "generation"} failed on $resolvedModel."
            }
            throw ImageStudioException(
                errorType = type,
                message = detail,
                isZeroQuota = zeroQuota,
                isRetryable = type == ImageStudioErrorType.NETWORK_ERROR ||
                    type == ImageStudioErrorType.GENERATION_FAILED ||
                    type == ImageStudioErrorType.EDIT_FAILED,
                cause = e
            )
        }

        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        val bitmap = imagePart?.image
            ?: throw ImageStudioException(
                errorType = if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
                message = "No image was returned by $resolvedModel. Ensure your prompt complies with safety policies and that your Firebase project has image generation quota."
            )

        return ImageGenResult(bitmap = bitmap, modelUsed = resolvedModel)
    }
}
