package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.core.CryptoManager
import com.example.data.local.ApiProviderEntity
import com.example.data.local.MessageRole
import com.example.data.local.ProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class ExternalAiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "ExternalAiService"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private fun decryptKey(provider: ApiProviderEntity): String {
        val key = CryptoManager.decrypt(provider.encryptedApiKey)
        if (key.isBlank()) {
            throw IllegalStateException(
                "No API key configured for \"${provider.name}\". Open API Management to add your key."
            )
        }
        return key
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val scaled = scaleBitmapIfLarge(bitmap, 1280)
        return try {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } finally {
            if (scaled !== bitmap && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    private fun scaleBitmapIfLarge(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    fun streamChat(request: ChatCompletionRequest): Flow<AiStreamEvent> = flow {
        val type = ProviderType.fromRaw(request.provider.providerType)
        when (type) {
            ProviderType.GEMINI_REST -> {
                val reply = callGeminiRest(request)
                emit(AiStreamEvent.Delta(reply, request.provider.modelId))
                emit(AiStreamEvent.Completed(reply, request.provider.modelId))
            }
            ProviderType.OPENAI_COMPATIBLE, ProviderType.CUSTOM -> {
                val reply = callOpenAiCompatible(request)
                emit(AiStreamEvent.Delta(reply, request.provider.modelId))
                emit(AiStreamEvent.Completed(reply, request.provider.modelId))
            }
            ProviderType.FIREBASE_AI -> {
                throw IllegalArgumentException("Firebase AI Logic requests must route through FirebaseAiService.")
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun callGeminiRest(req: ChatCompletionRequest): String {
        val apiKey = decryptKey(req.provider)
        val base = req.provider.baseUrl.trimEnd('/').ifBlank {
            ProviderType.GEMINI_REST.defaultBaseUrl
        }
        val model = req.provider.modelId.trim().ifBlank { ProviderType.GEMINI_REST.defaultModel }
        val url = "$base/models/$model:generateContent"

        val contents = JSONArray()
        req.history.filter { !it.isError && it.text.isNotBlank() }.takeLast(20).forEach { msg ->
            val role = if (msg.role == MessageRole.USER.raw) "user" else "model"
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                }
            )
        }

        val userParts = JSONArray()
        val att = req.attachment
        if (att != null && att.isImage && att.bitmap != null) {
            userParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", "image/jpeg")
                        put("data", bitmapToBase64Jpeg(att.bitmap))
                    }
                )
            )
        } else if (att != null && att.isPdf && att.rawBytes != null && att.rawBytes.isNotEmpty()) {
            userParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", "application/pdf")
                        put("data", Base64.encodeToString(att.rawBytes, Base64.NO_WRAP))
                    }
                )
            )
        }

        val textBody = buildString {
            if (req.webContextBlock.isNotBlank()) {
                append(req.webContextBlock).append("\n\n")
            }
            if (att != null && !att.isImage && !att.isPdf && !att.extractedText.isNullOrBlank()) {
                append("Attached file: ${att.name}\n```\n")
                append(att.extractedText.take(28_000))
                append("\n```\n\n")
            }
            append(req.userPrompt)
        }
        userParts.put(JSONObject().put("text", textBody))
        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", userParts)
        })

        val payload = JSONObject().apply {
            if (req.systemPrompt.isNotBlank()) {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", req.systemPrompt)))
                )
            }
            put("contents", contents)
        }

        // Send API key via header (never logged or placed in URL query string)
        val httpReq = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(httpReq).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseApiError(response.code, raw))
            }
            val json = JSONObject(raw)
            val candidates = json.optJSONArray("candidates")
            val text = candidates?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.let { parts ->
                    buildString {
                        for (i in 0 until parts.length()) {
                            append(parts.optJSONObject(i)?.optString("text", "").orEmpty())
                        }
                    }
                }.orEmpty()
            if (text.isBlank()) {
                throw IllegalStateException("Gemini REST API returned an empty response.")
            }
            return text
        }
    }

    private fun callOpenAiCompatible(req: ChatCompletionRequest): String {
        val apiKey = decryptKey(req.provider)
        val base = req.provider.baseUrl.trimEnd('/').ifBlank {
            ProviderType.OPENAI_COMPATIBLE.defaultBaseUrl
        }
        val model = req.provider.modelId.trim().ifBlank { ProviderType.OPENAI_COMPATIBLE.defaultModel }
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val messages = JSONArray()
        if (req.systemPrompt.isNotBlank()) {
            messages.put(JSONObject().apply {
                put("role", "system")
                put("content", req.systemPrompt)
            })
        }

        req.history.filter { !it.isError && it.text.isNotBlank() }.takeLast(20).forEach { msg ->
            messages.put(JSONObject().apply {
                put("role", if (msg.role == MessageRole.USER.raw) "user" else "assistant")
                put("content", msg.text)
            })
        }

        val att = req.attachment
        val combinedText = buildString {
            if (req.webContextBlock.isNotBlank()) {
                append(req.webContextBlock).append("\n\n")
            }
            if (att != null && !att.isImage && !att.extractedText.isNullOrBlank()) {
                append("Attached file: ${att.name}\n```\n")
                append(att.extractedText.take(24_000))
                append("\n```\n\n")
            } else if (att != null && att.isPdf && att.extractedText.isNullOrBlank()) {
                append("[Note: A PDF file (${att.name}) was attached, but this OpenAI-compatible text endpoint cannot process raw PDF bytes directly. Switch to Built-in Gemini or Google Gemini REST for direct PDF analysis.]\n\n")
            }
            append(req.userPrompt)
        }

        if (att != null && att.isImage && att.bitmap != null && req.provider.supportsVision) {
            val contentArray = JSONArray()
                .put(JSONObject().apply {
                    put("type", "text")
                    put("text", combinedText)
                })
                .put(JSONObject().apply {
                    put("type", "image_url")
                    put(
                        "image_url",
                        JSONObject().put("url", "data:image/jpeg;base64,${bitmapToBase64Jpeg(att.bitmap)}")
                    )
                })
            messages.put(JSONObject().apply {
                put("role", "user")
                put("content", contentArray)
            })
        } else {
            messages.put(JSONObject().apply {
                put("role", "user")
                put("content", combinedText)
            })
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("stream", false)
        }

        val httpReq = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(httpReq).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseApiError(response.code, raw))
            }
            val json = JSONObject(raw)
            val content = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
            if (content.isBlank()) {
                throw IllegalStateException("The provider returned an empty message.")
            }
            return content
        }
    }

    suspend fun testConnection(provider: ApiProviderEntity): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                val dummyReq = ChatCompletionRequest(
                    provider = provider,
                    systemPrompt = "Reply with OK only.",
                    history = emptyList(),
                    userPrompt = "Connection test ping."
                )
                val reply = when (ProviderType.fromRaw(provider.providerType)) {
                    ProviderType.GEMINI_REST -> callGeminiRest(dummyReq)
                    ProviderType.OPENAI_COMPATIBLE, ProviderType.CUSTOM -> callOpenAiCompatible(dummyReq)
                    ProviderType.FIREBASE_AI -> throw IllegalStateException("Use FirebaseAiService for Firebase AI.")
                }
                val elapsed = System.currentTimeMillis() - start
                ConnectionTestResult(
                    success = reply.isNotBlank(),
                    message = "Connected to ${provider.modelId} (${elapsed}ms)",
                    latencyMs = elapsed
                )
            } catch (e: Exception) {
                Log.e(TAG, "BYO provider connection test failed")
                val elapsed = System.currentTimeMillis() - start
                ConnectionTestResult(
                    success = false,
                    message = e.message ?: "Connection failed.",
                    latencyMs = elapsed
                )
            }
        }

    private fun bitmapToPngBytes(bitmap: Bitmap, maxDim: Int = 1280): ByteArray {
        val scaled = scaleBitmapIfLarge(bitmap, maxDim)
        return try {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        } finally {
            if (scaled !== bitmap && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    suspend fun generateOrEditImageGeminiRest(
        provider: ApiProviderEntity,
        prompt: String,
        inputBitmap: Bitmap? = null
    ): ImageGenResult = withContext(Dispatchers.IO) {
        val isEdit = inputBitmap != null
        val apiKey = try {
            decryptKey(provider)
        } catch (e: Exception) {
            throw ImageStudioException(ImageStudioErrorType.INVALID_API_KEY, e.message ?: "API key is missing.")
        }

        val model = provider.imageModelId.trim()
        if (model.isBlank() || isLikelyTextOnlyImageModel(model)) {
            throw ImageStudioException(
                ImageStudioErrorType.UNSUPPORTED_MODEL,
                "No valid image model is configured for \"${provider.name}\". A text-only model (${provider.modelId}) cannot generate or edit images. Open API Settings and set an image model (for example: gemini-2.5-flash-image or imagen-3.0-generate-002)."
            )
        }

        val base = provider.baseUrl.trimEnd('/').ifBlank { ProviderType.GEMINI_REST.defaultBaseUrl }

        // Imagen models use :predict (text-to-image only)
        if (model.lowercase().startsWith("imagen")) {
            if (isEdit) {
                throw ImageStudioException(
                    ImageStudioErrorType.UNSUPPORTED_MODEL,
                    "Model \"$model\" supports text-to-image generation only. Use a Gemini image model (e.g. gemini-2.5-flash-image) to edit photos."
                )
            }
            val url = "$base/models/$model:predict"
            val payload = JSONObject().apply {
                put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
                put("parameters", JSONObject().apply {
                    put("sampleCount", 1)
                    put("aspectRatio", "1:1")
                })
            }
            val req = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            executeImageRequest(req, model, isEdit = false) { raw ->
                val predictions = JSONObject(raw).optJSONArray("predictions")
                val b64 = predictions?.optJSONObject(0)?.optString("bytesBase64Encoded").orEmpty()
                if (b64.isBlank()) {
                    throw ImageStudioException(ImageStudioErrorType.GENERATION_FAILED, "Imagen API returned no image bytes.")
                }
                decodeBase64Bitmap(b64)
            }
        } else {
            val url = "$base/models/$model:generateContent"
            val parts = JSONArray()
            if (inputBitmap != null) {
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().apply {
                            put("mime_type", "image/jpeg")
                            put("data", bitmapToBase64Jpeg(inputBitmap))
                        }
                    )
                )
                parts.put(
                    JSONObject().put(
                        "text",
                        "Edit the provided photo according to this instruction while preserving the original subject unless changes are requested: $prompt"
                    )
                )
            } else {
                parts.put(JSONObject().put("text", prompt))
            }

            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().put("IMAGE").put("TEXT"))
                })
            }
            val req = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()

            executeImageRequest(req, model, isEdit = isEdit) { raw ->
                val candidates = JSONObject(raw).optJSONArray("candidates")
                val respParts = candidates?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: throw ImageStudioException(
                        if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
                        "Gemini returned no image output for \"$model\"."
                    )
                var base64Data = ""
                var fallbackText = ""
                for (i in 0 until respParts.length()) {
                    val p = respParts.optJSONObject(i) ?: continue
                    val inline = p.optJSONObject("inlineData") ?: p.optJSONObject("inline_data")
                    val data = inline?.optString("data").orEmpty()
                    if (data.isNotBlank()) {
                        base64Data = data
                        break
                    }
                    val t = p.optString("text")
                    if (t.isNotBlank()) fallbackText = t
                }
                if (base64Data.isBlank()) {
                    throw ImageStudioException(
                        if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
                        if (fallbackText.isNotBlank()) {
                            "Model returned text instead of an image: ${fallbackText.take(180)}"
                        } else {
                            "Model \"$model\" returned no image data. Confirm it supports image output."
                        }
                    )
                }
                decodeBase64Bitmap(base64Data)
            }
        }
    }

    suspend fun generateImageOpenAiCompatible(
        provider: ApiProviderEntity,
        prompt: String,
        inputBitmap: Bitmap? = null
    ): ImageGenResult = withContext(Dispatchers.IO) {
        val isEdit = inputBitmap != null
        val apiKey = try {
            decryptKey(provider)
        } catch (e: Exception) {
            throw ImageStudioException(ImageStudioErrorType.INVALID_API_KEY, e.message ?: "API key is missing.")
        }

        val model = provider.imageModelId.trim()
        if (model.isBlank() || isLikelyTextOnlyImageModel(model)) {
            throw ImageStudioException(
                ImageStudioErrorType.UNSUPPORTED_MODEL,
                "No valid image model is configured for \"${provider.name}\". A text-only model (${provider.modelId}) cannot generate or edit images. Open API Settings and configure an image model (e.g. gpt-image-1)."
            )
        }
        val base = provider.baseUrl.trimEnd('/').ifBlank {
            ProviderType.OPENAI_COMPATIBLE.defaultBaseUrl
        }

        if (inputBitmap != null) {
            val editUrl = "$base/images/edits"
            val pngBytes = bitmapToPngBytes(inputBitmap, maxDim = 1024)
            val effectivePrompt =
                "Preserve the original subject unless requested otherwise. $prompt"
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("model", model)
                .addFormDataPart("prompt", effectivePrompt)
                .addFormDataPart("n", "1")
                .addFormDataPart("size", "1024x1024")
                .addFormDataPart(
                    "image",
                    "source.png",
                    pngBytes.toRequestBody("image/png".toMediaType())
                )
                .build()

            val httpReq = Request.Builder()
                .url(editUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(body)
                .build()

            return@withContext executeImageRequest(httpReq, model, isEdit = true) { raw ->
                parseOpenAiImagePayload(raw, isEdit = true)
            }
        }

        val genUrl = "$base/images/generations"
        val isGptImage = model.lowercase().startsWith("gpt-image")

        fun buildGenRequest(includeResponseFormat: Boolean): Request {
            val payload = JSONObject().apply {
                put("model", model)
                put("prompt", prompt)
                put("n", 1)
                put("size", "1024x1024")
                if (includeResponseFormat) {
                    put("response_format", "b64_json")
                }
            }
            return Request.Builder()
                .url(genUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
        }

        try {
            executeImageRequest(buildGenRequest(includeResponseFormat = !isGptImage), model, isEdit = false) { raw ->
                parseOpenAiImagePayload(raw, isEdit = false)
            }
        } catch (e: ImageStudioException) {
            // Never retry quota / rate-limit errors. Only retry once if an OpenAI-compatible model rejects response_format.
            if (!isGptImage &&
                e.errorType != ImageStudioErrorType.INSUFFICIENT_QUOTA &&
                !e.isZeroQuota &&
                e.message.contains("response_format", ignoreCase = true)
            ) {
                executeImageRequest(buildGenRequest(includeResponseFormat = false), model, isEdit = false) { raw ->
                    parseOpenAiImagePayload(raw, isEdit = false)
                }
            } else {
                throw e
            }
        }
    }

    private fun executeImageRequest(
        request: Request,
        model: String,
        isEdit: Boolean,
        parser: (String) -> Bitmap
    ): ImageGenResult {
        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val parsedMsg = parseApiError(response.code, raw)
                    val errType = classifyImageError(parsedMsg, httpCode = response.code, isEdit = isEdit)
                    val zeroQuota = errType == ImageStudioErrorType.INSUFFICIENT_QUOTA &&
                        (isZeroQuotaError(parsedMsg) || isZeroQuotaError(raw))
                    val finalMessage = if (zeroQuota) {
                        "Quota unavailable for $model: the provider reported a Free Tier quota limit of 0. Retrying will not add quota — enable billing on this provider or switch to another compatible image provider in API Settings."
                    } else if (errType == ImageStudioErrorType.INSUFFICIENT_QUOTA) {
                        "Quota or rate limit exceeded for $model: $parsedMsg"
                    } else {
                        parsedMsg
                    }
                    throw ImageStudioException(
                        errorType = errType,
                        message = finalMessage,
                        isZeroQuota = zeroQuota,
                        isRetryable = errType != ImageStudioErrorType.INSUFFICIENT_QUOTA &&
                            errType != ImageStudioErrorType.INVALID_API_KEY &&
                            errType != ImageStudioErrorType.UNSUPPORTED_MODEL &&
                            !zeroQuota
                    )
                }
                val bitmap = parser(raw)
                return ImageGenResult(bitmap = bitmap, modelUsed = model)
            }
        } catch (e: ImageStudioException) {
            throw e
        } catch (e: IOException) {
            throw ImageStudioException(
                errorType = ImageStudioErrorType.NETWORK_ERROR,
                message = "Network error while connecting to the image provider. Check your internet connection and tap Try Again.",
                cause = e
            )
        } catch (e: Exception) {
            throw ImageStudioException(
                errorType = if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
                message = e.localizedMessage ?: "Failed to process image response.",
                cause = e
            )
        }
    }

    private fun parseOpenAiImagePayload(raw: String, isEdit: Boolean): Bitmap {
        val dataObj = JSONObject(raw).optJSONArray("data")?.optJSONObject(0)
            ?: throw ImageStudioException(
                if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
                "Image API returned no image data."
            )
        val b64 = dataObj.optString("b64_json")
        if (b64.isNotBlank()) {
            return decodeBase64Bitmap(b64)
        }
        val imgUrl = dataObj.optString("url")
        if (imgUrl.isNotBlank()) {
            val dlReq = Request.Builder().url(imgUrl).get().build()
            client.newCall(dlReq).execute().use { dlResp ->
                if (!dlResp.isSuccessful) {
                    throw ImageStudioException(
                        ImageStudioErrorType.NETWORK_ERROR,
                        "Failed to download generated image (HTTP ${dlResp.code})."
                    )
                }
                val imgBytes = dlResp.body?.bytes()
                    ?: throw ImageStudioException(ImageStudioErrorType.NETWORK_ERROR, "Downloaded image was empty.")
                return BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                    ?: throw ImageStudioException(
                        if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
                        "Could not decode downloaded image."
                    )
            }
        }
        throw ImageStudioException(
            if (isEdit) ImageStudioErrorType.EDIT_FAILED else ImageStudioErrorType.GENERATION_FAILED,
            "Image API response contained neither image bytes nor a URL."
        )
    }

    private fun decodeBase64Bitmap(base64Data: String): Bitmap {
        val cleaned = base64Data.substringAfter("base64,", base64Data).trim()
        val bytes = Base64.decode(cleaned, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw ImageStudioException(
                ImageStudioErrorType.GENERATION_FAILED,
                "Could not decode returned image bytes."
            )
    }

    private fun parseApiError(code: Int, rawBody: String): String {
        val extracted = try {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        return when (code) {
            401 -> extracted ?: "Authentication failed (HTTP 401). Please check your API key."
            403 -> extracted ?: "Access denied (HTTP 403). Verify API key permissions and model access."
            404 -> extracted ?: "Endpoint or model not found (HTTP 404). Check Base URL and Model ID."
            429 -> extracted ?: "Rate limit or quota exceeded (HTTP 429). Please retry later."
            else -> extracted ?: "API request failed with HTTP $code."
        }
    }
}
