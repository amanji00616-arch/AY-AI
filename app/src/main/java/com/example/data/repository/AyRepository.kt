package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.core.AppPrefs
import com.example.core.AssistantLanguage
import com.example.core.AssistantTone
import com.example.core.AyIdentityHelper
import com.example.core.CryptoManager
import com.example.core.ensureFirebaseInitialized
import com.example.core.lastFirebaseInitError
import com.example.data.ai.AiStreamEvent
import com.example.data.ai.AttachedPayload
import com.example.data.ai.ChatCompletionRequest
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.ExternalAiService
import com.example.data.ai.FirebaseAiService
import com.example.data.ai.ImageGenResult
import com.example.data.files.FileAttachmentHelper
import com.example.data.local.ApiProviderEntity
import com.example.data.local.AyDao
import com.example.data.local.ConversationEntity
import com.example.data.local.GeneratedImageEntity
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProviderType
import com.example.data.local.WebSource
import com.example.data.search.WebSearchService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AyRepository(
    private val context: Context,
    private val dao: AyDao,
    val prefs: AppPrefs,
    private val firebaseAi: FirebaseAiService = FirebaseAiService(context.applicationContext),
    private val externalAi: ExternalAiService = ExternalAiService(),
    private val webSearch: WebSearchService = WebSearchService()
) {
    suspend fun ensureDefaultProviderSeeded() {
        val firebaseReady = ensureFirebaseInitialized(context)
        val status = if (firebaseReady) "ok" else "error"
        val statusMessage = if (firebaseReady) {
            "Ready via Firebase App Check (no API key required)"
        } else {
            lastFirebaseInitError ?: "FirebaseApp not initialized in this build. Add a BYO API key below or rebuild with app/google-services.json."
        }
        if (dao.countProviders() == 0) {
            dao.insertProvider(
                ApiProviderEntity(
                    name = "Built-in Gemini",
                    providerType = ProviderType.FIREBASE_AI.raw,
                    baseUrl = ProviderType.FIREBASE_AI.defaultBaseUrl,
                    modelId = FirebaseAiService.PRIMARY_MODEL,
                    imageModelId = FirebaseAiService.DEFAULT_IMAGE_MODEL,
                    encryptedApiKey = "",
                    supportsVision = true,
                    supportsImageGen = true,
                    isBuiltIn = true,
                    isActive = true,
                    lastTestStatus = status,
                    lastTestMessage = statusMessage
                )
            )
        } else {
            val allProviders = dao.getProvidersList()
            val builtIn = allProviders.firstOrNull { it.isBuiltIn }
            if (builtIn != null && (builtIn.lastTestStatus != status || builtIn.lastTestMessage != statusMessage)) {
                dao.updateProvider(
                    builtIn.copy(
                        lastTestStatus = status,
                        lastTestMessage = statusMessage,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            val active = dao.getActiveProvider()
            if (active == null) {
                val fallback = allProviders.firstOrNull { !it.isBuiltIn && it.encryptedApiKey.isNotBlank() }
                    ?: allProviders.firstOrNull()
                if (fallback != null) dao.setActiveProvider(fallback.id)
            } else if (!firebaseReady && active.isBuiltIn) {
                // If Built-in Gemini lacks google-services.json in a standalone APK, automatically
                // use any configured BYO provider instead of stranding the user on an error.
                val readyByo = allProviders.firstOrNull { !it.isBuiltIn && it.encryptedApiKey.isNotBlank() }
                if (readyByo != null) dao.setActiveProvider(readyByo.id)
            }
        }
    }

    // Conversations
    fun observeConversations(query: String): Flow<List<ConversationEntity>> =
        if (query.isBlank()) dao.observeConversations() else dao.searchConversations(query.trim())

    suspend fun createConversation(title: String = "New Chat"): Long =
        dao.insertConversation(ConversationEntity(title = title))

    suspend fun renameConversation(id: Long, title: String) =
        dao.renameConversation(id, title.trim().ifBlank { "Untitled Chat" })

    suspend fun togglePinConversation(conversation: ConversationEntity) =
        dao.setConversationPinned(conversation.id, !conversation.isPinned)

    suspend fun deleteConversation(id: Long) = dao.deleteConversationById(id)

    suspend fun clearConversationMessages(id: Long) = dao.clearConversationMessages(id)

    // Messages
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesList(conversationId: Long): List<MessageEntity> =
        dao.getMessagesList(conversationId)

    suspend fun insertMessage(message: MessageEntity): Long {
        val id = dao.insertMessage(message)
        dao.touchConversation(message.conversationId)
        return id
    }

    suspend fun updateMessage(message: MessageEntity) = dao.updateMessage(message)

    suspend fun deleteMessageById(id: Long) = dao.deleteMessageById(id)

    // Memories
    fun observeMemories(): Flow<List<MemoryEntity>> = dao.observeMemories()

    suspend fun addMemory(content: String, category: MemoryCategory): Long =
        dao.insertMemory(
            MemoryEntity(
                content = content.trim(),
                category = category.raw,
                isEnabled = true
            )
        )

    suspend fun updateMemory(memory: MemoryEntity) =
        dao.updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteMemory(memory: MemoryEntity) = dao.deleteMemory(memory)

    // API Providers
    fun observeProviders(): Flow<List<ApiProviderEntity>> = dao.observeProviders()

    suspend fun getActiveProvider(): ApiProviderEntity {
        ensureDefaultProviderSeeded()
        return dao.getActiveProvider() ?: dao.getProvidersList().first()
    }

    suspend fun setActiveProvider(id: Long) = dao.setActiveProvider(id)

    suspend fun saveProvider(
        existingId: Long?,
        name: String,
        type: ProviderType,
        baseUrl: String,
        modelId: String,
        imageModelId: String,
        plainApiKey: String?,
        supportsVision: Boolean,
        supportsImageGen: Boolean,
        makeActive: Boolean
    ): Long {
        val existing = existingId?.let { dao.getProviderById(it) }
        val encryptedKey = when {
            type == ProviderType.FIREBASE_AI -> ""
            plainApiKey != null && plainApiKey.isNotBlank() -> CryptoManager.encrypt(plainApiKey.trim())
            existing != null -> existing.encryptedApiKey
            else -> ""
        }
        val entity = ApiProviderEntity(
            id = existing?.id ?: 0,
            name = name.trim().ifBlank { type.displayName },
            providerType = type.raw,
            baseUrl = baseUrl.trim().ifBlank { type.defaultBaseUrl },
            modelId = modelId.trim().ifBlank { type.defaultModel },
            imageModelId = imageModelId.trim(),
            encryptedApiKey = encryptedKey,
            supportsVision = supportsVision,
            supportsImageGen = supportsImageGen,
            isBuiltIn = existing?.isBuiltIn ?: false,
            isActive = existing?.isActive ?: false,
            lastTestStatus = existing?.lastTestStatus ?: "untested",
            lastTestMessage = existing?.lastTestMessage.orEmpty(),
            updatedAt = System.currentTimeMillis()
        )
        val savedId = dao.insertProvider(entity)
        if (makeActive) {
            dao.setActiveProvider(savedId)
        }
        return savedId
    }

    suspend fun deleteCustomProvider(id: Long) {
        val target = dao.getProviderById(id) ?: return
        if (target.isBuiltIn) return
        val wasActive = target.isActive
        dao.deleteCustomProvider(id)
        if (wasActive) {
            dao.getProvidersList().firstOrNull()?.let { dao.setActiveProvider(it.id) }
        }
    }

    suspend fun testProviderConnection(provider: ApiProviderEntity): ConnectionTestResult {
        val result = when (ProviderType.fromRaw(provider.providerType)) {
            ProviderType.FIREBASE_AI -> firebaseAi.testConnection(provider.modelId)
            ProviderType.GEMINI_REST,
            ProviderType.OPENAI_COMPATIBLE,
            ProviderType.CUSTOM -> externalAi.testConnection(provider)
        }
        dao.updateProvider(
            provider.copy(
                lastTestStatus = if (result.success) "ok" else "error",
                lastTestMessage = result.message,
                updatedAt = System.currentTimeMillis()
            )
        )
        return result
    }

    // Web Search
    suspend fun performWebSearch(query: String): List<WebSource> =
        webSearch.search(
            query = query,
            provider = prefs.webSearchProvider,
            apiKey = prefs.webSearchApiKey,
            cx = prefs.webSearchCx
        )

    fun buildWebContextBlock(sources: List<WebSource>): String =
        webSearch.buildContextBlock(sources)

    // AI Chat
    fun streamAssistantReply(
        provider: ApiProviderEntity,
        history: List<MessageEntity>,
        userPrompt: String,
        attachment: AttachedPayload?,
        webContextBlock: String
    ): Flow<AiStreamEvent> = flow {
        if (attachment == null) {
            val directIdentityReply = AyIdentityHelper.matchDirectIdentityReply(userPrompt, prefs.language)
            if (directIdentityReply != null) {
                emit(AiStreamEvent.Delta(directIdentityReply, AyIdentityHelper.ASSISTANT_NAME))
                emit(AiStreamEvent.Completed(directIdentityReply, AyIdentityHelper.ASSISTANT_NAME))
                return@flow
            }
        }
        val systemPrompt = buildSystemPrompt()
        val request = ChatCompletionRequest(
            provider = provider,
            systemPrompt = systemPrompt,
            history = history,
            userPrompt = userPrompt,
            attachment = attachment,
            webContextBlock = webContextBlock
        )
        val stream = when (ProviderType.fromRaw(provider.providerType)) {
            ProviderType.FIREBASE_AI -> firebaseAi.streamChat(request)
            ProviderType.GEMINI_REST,
            ProviderType.OPENAI_COMPATIBLE,
            ProviderType.CUSTOM -> externalAi.streamChat(request)
        }
        stream.collect { emit(it) }
    }

    private suspend fun buildSystemPrompt(): String {
        val langHint = when (prefs.language) {
            AssistantLanguage.AUTO -> "Match the user's language naturally (English, Hindi in Devanagari, or Hinglish)."
            AssistantLanguage.ENGLISH -> "Respond in clear, natural English."
            AssistantLanguage.HINDI -> "Respond in clear, natural Hindi (Devanagari script) unless code or technical symbols are needed."
            AssistantLanguage.HINGLISH -> "Respond in natural, easy-to-read Hinglish (Hindi written in Latin script mixed with clear English technical terms)."
        }
        val toneHint = when (prefs.tone) {
            AssistantTone.BALANCED -> "Be clear, well-structured, and helpful without repeating unnecessary information."
            AssistantTone.CONCISE -> "Keep responses concise, direct, and easy to scan."
            AssistantTone.BEGINNER -> "Explain concepts simply for beginners using clear analogies and everyday examples."
            AssistantTone.DETAILED -> "Give thorough, step-by-step explanations with formulas, examples, and edge cases."
        }
        val memories = if (prefs.memoryEnabled) dao.getEnabledMemories() else emptyList()
        return buildString {
            append(AyIdentityHelper.buildIdentitySystemInstruction())
            append("\n\n")
            append("You are ${AyIdentityHelper.ASSISTANT_NAME}, a knowledgeable, accurate, and friendly personal AI assistant developed by ${AyIdentityHelper.DEVELOPER_NAME}. ")
            append(langHint).append(" ")
            append(toneHint).append(" ")
            append("When writing code, use fenced markdown code blocks with the language tag (e.g. ```kotlin, ```python, ```html, ```js) and prioritize clean, secure, bug-free solutions. Never claim to have executed untrusted code. ")
            append("When solving mathematics or science problems, double-check every arithmetic step carefully and show clear step-by-step reasoning. ")
            append("When web search results are provided, cite source names clearly and distinguish current web information from general AI knowledge. Never pretend you searched the internet if no web search results were supplied.")
            if (memories.isNotEmpty()) {
                append("\n\nUser-approved preferences and memories (use naturally only when relevant):\n")
                memories.forEach { mem ->
                    append("- [${MemoryCategory.fromRaw(mem.category).label}] ${mem.content}\n")
                }
            }
        }
    }

    // Image Generation
    fun observeGeneratedImages(): Flow<List<GeneratedImageEntity>> = dao.observeGeneratedImages()

    suspend fun generateOrEditImage(
        prompt: String,
        inputBitmap: Bitmap? = null
    ): GeneratedImageEntity {
        val provider = getActiveProvider()
        val result: ImageGenResult = when (ProviderType.fromRaw(provider.providerType)) {
            ProviderType.FIREBASE_AI -> firebaseAi.generateOrEditImage(
                prompt = prompt,
                modelId = provider.imageModelId.ifBlank { FirebaseAiService.DEFAULT_IMAGE_MODEL },
                inputBitmap = inputBitmap
            )
            ProviderType.OPENAI_COMPATIBLE, ProviderType.CUSTOM -> {
                if (inputBitmap != null) {
                    throw IllegalStateException(
                        "Image editing with a reference image is currently supported on Built-in Gemini. Switch providers or generate from text."
                    )
                }
                externalAi.generateImageOpenAiCompatible(provider, prompt)
            }
            ProviderType.GEMINI_REST -> {
                throw IllegalStateException(
                    "Direct image generation is configured for Built-in Gemini (Firebase AI) or OpenAI-compatible image models (e.g. gpt-image-1). Switch active provider in API Management."
                )
            }
        }
        val savedFile = FileAttachmentHelper.saveGeneratedImage(context, result.bitmap)
        val entity = GeneratedImageEntity(
            prompt = prompt.trim(),
            localPath = savedFile.absolutePath,
            modelUsed = result.modelUsed,
            isEdit = inputBitmap != null
        )
        val id = dao.insertGeneratedImage(entity)
        return entity.copy(id = id)
    }

    suspend fun deleteGeneratedImage(item: GeneratedImageEntity) {
        dao.deleteGeneratedImageById(item.id)
        try {
            java.io.File(item.localPath).delete()
        } catch (_: Exception) {
        }
    }

    // Full Privacy Wipe
    suspend fun eraseAllLocalData() {
        dao.deleteAllConversations()
        dao.deleteAllMemories()
        dao.deleteAllGeneratedImages()
        dao.deleteAllCustomProviders()
        FileAttachmentHelper.clearLocalMediaCache(context)
        prefs.clearAllSecretsAndSettings()
        ensureDefaultProviderSeeded()
    }
}
