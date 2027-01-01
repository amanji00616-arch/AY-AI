package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class MessageRole(val raw: String) {
    USER("user"),
    ASSISTANT("assistant");

    companion object {
        fun fromRaw(raw: String): MessageRole = if (raw == USER.raw) USER else ASSISTANT
    }
}

enum class AttachmentType(val raw: String) {
    NONE("none"),
    IMAGE("image"),
    PDF("pdf"),
    TEXT_FILE("text_file"),
    CODE_FILE("code_file");

    companion object {
        fun fromRaw(raw: String?): AttachmentType =
            entries.firstOrNull { it.raw == raw } ?: NONE
    }
}

enum class ProviderType(val raw: String, val displayName: String, val defaultBaseUrl: String, val defaultModel: String) {
    FIREBASE_AI(
        raw = "firebase_ai",
        displayName = "Built-in Gemini (Firebase AI)",
        defaultBaseUrl = "Managed by Firebase App Check",
        defaultModel = "gemini-4-hydrogen"
    ),
    GEMINI_REST(
        raw = "gemini_rest",
        displayName = "Google Gemini API (BYO Key)",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash"
    ),
    OPENAI_COMPATIBLE(
        raw = "openai_compatible",
        displayName = "OpenAI-Compatible (BYO Key)",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini"
    ),
    CUSTOM(
        raw = "custom",
        displayName = "Custom OpenAI-Style Endpoint",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile"
    );

    companion object {
        fun fromRaw(raw: String?): ProviderType =
            entries.firstOrNull { it.raw == raw } ?: FIREBASE_AI
    }
}

enum class MemoryCategory(val raw: String, val label: String) {
    PREFERENCE("preference", "Preference"),
    PROFILE("profile", "About Me"),
    PROJECT("project", "Ongoing Project"),
    EDUCATION("education", "Study & Math"),
    CODING("coding", "Coding Style"),
    LANGUAGE("language", "Language");

    companion object {
        fun fromRaw(raw: String?): MemoryCategory =
            entries.firstOrNull { it.raw == raw } ?: PREFERENCE
    }
}

enum class TaskCategory(val raw: String, val label: String) {
    DAILY("daily", "Daily Plan"),
    STUDY("study", "Study Plan"),
    PROJECT("project", "Project"),
    PERSONAL("personal", "Personal");

    companion object {
        fun fromRaw(raw: String?): TaskCategory =
            entries.firstOrNull { it.raw == raw } ?: DAILY
    }
}

enum class TaskPriority(val raw: String, val label: String) {
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.raw == raw } ?: MEDIUM
    }
}

data class WebSource(
    val title: String,
    val url: String,
    val snippet: String,
    val domain: String
) {
    companion object {
        fun listToJson(list: List<WebSource>): String {
            if (list.isEmpty()) return ""
            val arr = JSONArray()
            list.forEach { src ->
                arr.put(JSONObject().apply {
                    put("title", src.title)
                    put("url", src.url)
                    put("snippet", src.snippet)
                    put("domain", src.domain)
                })
            }
            return arr.toString()
        }

        fun listFromJson(json: String): List<WebSource> {
            if (json.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val url = o.optString("url")
                    if (url.isBlank()) return@mapNotNull null
                    WebSource(
                        title = o.optString("title", url),
                        url = url,
                        snippet = o.optString("snippet", ""),
                        domain = o.optString("domain", "")
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val attachmentType: String = AttachmentType.NONE.raw,
    val attachmentName: String = "",
    val attachmentLocalPath: String = "",
    val attachmentMime: String = "",
    val webSourcesJson: String = "",
    val generatedImagePath: String = "",
    val modelUsed: String = "",
    val isError: Boolean = false,
    val usedWebSearch: Boolean = false
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val category: String = MemoryCategory.PREFERENCE.raw,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "api_providers")
data class ApiProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val providerType: String,
    val baseUrl: String,
    val modelId: String,
    val imageModelId: String = "",
    val encryptedApiKey: String = "",
    val supportsVision: Boolean = true,
    val supportsImageGen: Boolean = false,
    val isBuiltIn: Boolean = false,
    val isActive: Boolean = false,
    val lastTestStatus: String = "untested", // untested, ok, error
    val lastTestMessage: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "generated_images")
data class GeneratedImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prompt: String,
    val localPath: String,
    val modelUsed: String,
    val isEdit: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = TaskCategory.DAILY.raw,
    val priority: String = TaskPriority.MEDIUM.raw,
    val dueAtMillis: Long? = null,
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "General",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class StudyKind(val raw: String, val label: String) {
    STUDY("study", "Study Session"),
    HOMEWORK("homework", "Homework"),
    REVISION("revision", "Revision"),
    TEST_PREP("test_prep", "Test Prep");

    companion object {
        fun fromRaw(raw: String?): StudyKind =
            entries.firstOrNull { it.raw == raw } ?: STUDY
    }
}

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val topic: String,
    val kind: String = StudyKind.STUDY.raw,
    val durationMinutes: Int = 30,
    val dueAtMillis: Long? = null,
    val isCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

