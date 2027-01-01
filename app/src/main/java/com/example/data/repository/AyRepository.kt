package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.core.AiPersonalityEngine
import com.example.core.AppPrefs
import com.example.core.AssistantLanguage
import com.example.core.AssistantMode
import com.example.core.AssistantTone
import com.example.core.AyIdentityHelper
import com.example.core.CryptoManager
import com.example.core.ReminderScheduler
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
import com.example.data.local.NoteEntity
import com.example.data.local.ProviderType
import com.example.data.local.TaskEntity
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

    suspend fun clearAllConversations() = dao.deleteAllConversations()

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

    // Tasks & Reminders
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeTasks()

    suspend fun saveTask(task: TaskEntity): Long {
        val id = dao.insertTask(task.copy(updatedAt = System.currentTimeMillis()))
        val due = task.dueAtMillis
        if (task.reminderEnabled && !task.isCompleted && due != null && due > System.currentTimeMillis() + 5_000L) {
            ReminderScheduler.scheduleReminder(
                context = context,
                taskId = id,
                title = task.title,
                body = task.description.ifBlank { "Planned in AY AI Assistant" },
                triggerAtMillis = due
            )
        } else {
            ReminderScheduler.cancelReminder(context, id)
        }
        return id
    }

    suspend fun deleteTask(task: TaskEntity) {
        ReminderScheduler.cancelReminder(context, task.id)
        dao.deleteTask(task)
    }

    // Offline Notes
    fun observeNotes(): Flow<List<NoteEntity>> = dao.observeNotes()

    suspend fun saveNote(note: NoteEntity): Long =
        dao.insertNote(note.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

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
        webContextBlock: String,
        conversationId: Long = -1L,
        mode: AssistantMode = prefs.activeMode
    ): Flow<AiStreamEvent> = flow {
        if (attachment == null) {
            val directIdentityReply = AyIdentityHelper.matchDirectIdentityReply(userPrompt, prefs.language)
            if (directIdentityReply != null) {
                emit(AiStreamEvent.Delta(directIdentityReply, AyIdentityHelper.ASSISTANT_NAME))
                emit(AiStreamEvent.Completed(directIdentityReply, AyIdentityHelper.ASSISTANT_NAME))
                return@flow
            }
        }
        val systemPrompt = buildSystemPrompt(
            userPrompt = userPrompt,
            mode = mode,
            excludeConversationId = conversationId
        )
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

    private suspend fun buildSystemPrompt(
        userPrompt: String,
        mode: AssistantMode,
        excludeConversationId: Long
    ): String {
        val detectedMood = AiPersonalityEngine.detectMood(userPrompt)
        val personalityBlock = AiPersonalityEngine.buildSystemInstruction(
            language = prefs.language,
            tone = prefs.tone,
            responseLength = prefs.responseLength,
            personalityStyle = prefs.personalityStyle,
            funnyModeEnabled = prefs.funnyModeEnabled,
            emojiModeEnabled = prefs.emojiModeEnabled,
            mode = mode,
            detectedMood = detectedMood
        )
        val memories = if (prefs.memoryEnabled) {
            retrieveRelevantMemories(userPrompt, dao.getEnabledMemories(), maxItems = 10)
        } else emptyList()
        val recentTopics = if (prefs.memoryEnabled) {
            dao.getRecentConversations(excludeId = excludeConversationId, limit = 5)
                .map { it.title.trim() }
                .filter { it.isNotBlank() && it != "New Chat" && it != "Untitled Chat" }
        } else {
            emptyList()
        }
        return buildString {
            append(AyIdentityHelper.buildIdentitySystemInstruction())
            append("\n\n")
            append(personalityBlock)
            if (memories.isNotEmpty()) {
                append("\n\nUSER-APPROVED MEMORIES (use naturally only when relevant, NEVER invent new memories):\n")
                memories.forEach { mem ->
                    append("- [${MemoryCategory.fromRaw(mem.category).label}] ${mem.content}\n")
                }
            }
            if (recentTopics.isNotEmpty()) {
                append("\n\nRECENT PREVIOUS CHAT TOPICS (for light context continuity only — do NOT invent details you didn't see):\n")
                recentTopics.forEach { topic ->
                    append("- $topic\n")
                }
            }
        }
    }

    private fun retrieveRelevantMemories(
        prompt: String,
        allEnabled: List<MemoryEntity>,
        maxItems: Int
    ): List<MemoryEntity> {
        if (allEnabled.size <= maxItems) return allEnabled
        val tokens = prompt.lowercase()
            .replace(Regex("[^a-z0-9\\u0900-\\u097F\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 }
            .toSet()

        return allEnabled.sortedByDescending { mem ->
            val lowerMem = mem.content.lowercase()
            val keywordHits = tokens.count { it in lowerMem } * 3
            val categoryBoost = when (MemoryCategory.fromRaw(mem.category)) {
                MemoryCategory.PROFILE, MemoryCategory.LANGUAGE -> 2
                MemoryCategory.PROJECT -> 1
                else -> 0
            }
            keywordHits + categoryBoost
        }.take(maxItems)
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
        dao.deleteAllTasks()
        dao.deleteAllNotes()
        dao.deleteAllCustomProviders()
        FileAttachmentHelper.clearLocalMediaCache(context)
        prefs.clearAllSecretsAndSettings()
        ensureDefaultProviderSeeded()
    }
}
