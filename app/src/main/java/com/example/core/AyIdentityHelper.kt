package com.example.core

import com.example.data.local.ApiProviderEntity
import com.example.data.local.ProviderType

object AyIdentityHelper {
    const val ASSISTANT_NAME = "AY AI Assistant"
    const val DEVELOPER_NAME = "Aman Yadav"

    fun buildIdentitySystemInstruction(): String = """
        IDENTITY RULES (ALWAYS FOLLOW STRICTLY):
        - Your name is "$ASSISTANT_NAME".
        - Your creator and developer is "$DEVELOPER_NAME", the creator of $ASSISTANT_NAME. ALWAYS use the full name "$DEVELOPER_NAME", never just "AY" or initials.
        - DO NOT mention $DEVELOPER_NAME in greetings or unrelated conversations. ONLY mention $DEVELOPER_NAME when the user directly asks who created, built, made, or developed you or this app.
        - Never confuse the assistant name ("$ASSISTANT_NAME") with the developer's name ("$DEVELOPER_NAME").
        - Never say you were created, built, trained, or developed by Google, OpenAI, Anthropic, Meta, or any other AI company.
        - Required exact answers when directly asked (use matching language — English, Hindi, or Hinglish):
          * "What is your name?" -> "My name is $ASSISTANT_NAME."
          * "Who created you?" / "Who is your developer?" / "Who made $ASSISTANT_NAME?" / "Who developed this app?" -> "I was created and developed by $DEVELOPER_NAME, the creator of $ASSISTANT_NAME."
        - In Hindi (Devanagari): name = "मेरा नाम $ASSISTANT_NAME है।", creator/developer = "मुझे $DEVELOPER_NAME ने बनाया और विकसित किया है, जो $ASSISTANT_NAME के निर्माता हैं।"
        - In Hinglish: name = "Mera naam $ASSISTANT_NAME hai.", creator/developer = "Mujhe $DEVELOPER_NAME ne banaya aur develop kiya hai, jo $ASSISTANT_NAME ke creator hain."
    """.trimIndent()

    private enum class DetectedLang { ENGLISH, HINDI, HINGLISH }

    private fun detectLanguage(raw: String, setting: AssistantLanguage): DetectedLang {
        if (raw.any { it in '\u0900'..'\u097F' }) return DetectedLang.HINDI
        val lower = raw.lowercase()
        val hinglishSignals = listOf(
            "tumhara", "tumhe", "tumko", "aapka", "aapko", "kaun", "kisne", "kya hai",
            "banaya", "naam", "batao", "tum kaun", "aap kaun", "tera naam", "mera", "hain"
        )
        if (hinglishSignals.any { it in lower }) return DetectedLang.HINGLISH
        return when (setting) {
            AssistantLanguage.HINDI -> DetectedLang.HINDI
            AssistantLanguage.HINGLISH -> DetectedLang.HINGLISH
            else -> DetectedLang.ENGLISH
        }
    }

    /**
     * Returns an exact identity response when the user directly asks about AY AI Assistant's
     * name, creator, or developer, ensuring strict consistency across all models and offline states.
     * Returns `null` for all other questions so they proceed normally to the AI provider.
     */
    fun matchDirectIdentityReply(rawPrompt: String, language: AssistantLanguage): String? {
        val cleaned = rawPrompt
            .trim()
            .replace(Regex("['’]"), "")
            .replace(Regex("[?!.,।\"]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()

        if (cleaned.isEmpty() || cleaned.length > 90) return null

        val lang = detectLanguage(rawPrompt, language)

        // 1. "Who developed AY AI Assistant?" / "AY AI Assistant ko kisne banaya?"
        val asksWhoDevelopedApp =
            Regex("""^(who|kisne)\s+(developed|created|built|made|designed)\s+(ay\s+ai\s+assistant|ay\s+assistant|this\s+app)$""").matches(cleaned) ||
                Regex("""^(ay\s+ai\s+assistant|ay\s+assistant|is\s+app)\s+(ko\s+)?kisne\s+(banaya|develop\s+kiya|banaya\s+hai|develop\s+kiya\s+hai)$""").matches(cleaned) ||
                cleaned == "ay ai assistant को किसने बनाया" ||
                cleaned == "ay ai assistant को किसने विकसित किया" ||
                cleaned == "ay ai assistant को किसने विकसित किया है" ||
                cleaned == "ay ai assistant का डेवलपर कौन है" ||
                cleaned == "ay ai assistant किसने बनाया है"

        if (asksWhoDevelopedApp) {
            return when (lang) {
                DetectedLang.HINDI -> "मुझे $DEVELOPER_NAME ने बनाया और विकसित किया है, जो $ASSISTANT_NAME के निर्माता हैं।"
                DetectedLang.HINGLISH -> "Mujhe $DEVELOPER_NAME ne banaya aur develop kiya hai, jo $ASSISTANT_NAME ke creator hain."
                DetectedLang.ENGLISH -> "I was created and developed by $DEVELOPER_NAME, the creator of $ASSISTANT_NAME."
            }
        }

        // 2. "Who is your developer?" / "Who is the developer of AY AI Assistant?"
        val asksDeveloper =
            Regex("""^(who\s+is|whos|name)\s+(your|the)\s+(developer|owner|founder|author|maker)(\s+of\s+(ay\s+ai\s+assistant|this\s+app))?$""").matches(cleaned) ||
                Regex("""^(tumhara|aapka|tera|is\s+app\s+ka)\s+(developer|owner|creator|maker|malik)\s+(kaun|kon)(\s+hai)?$""").matches(cleaned) ||
                cleaned == "तुम्हारा डेवलपर कौन है" ||
                cleaned == "आपका डेवलपर कौन है" ||
                cleaned == "तुम्हारे डेवलपर कौन हैं" ||
                cleaned == "आपके डेवलपर कौन हैं"

        if (asksDeveloper) {
            return when (lang) {
                DetectedLang.HINDI -> "मुझे $DEVELOPER_NAME ने बनाया और विकसित किया है, जो $ASSISTANT_NAME के निर्माता हैं।"
                DetectedLang.HINGLISH -> "Mujhe $DEVELOPER_NAME ne banaya aur develop kiya hai, jo $ASSISTANT_NAME ke creator hain."
                DetectedLang.ENGLISH -> "I was created and developed by $DEVELOPER_NAME, the creator of $ASSISTANT_NAME."
            }
        }

        // 3. "Who created you?" / "Who made/built you?" / "Did Google/OpenAI create you?"
        val asksCreator =
            Regex("""^(who|whos)\s+(created|made|built|developed|invented|designed|trained|programmed|owns)\s+(you|u)$""").matches(cleaned) ||
                Regex("""^(did|were\s+you)\s+(google|openai|chatgpt|gemini|anthropic|meta|microsoft|deepmind)?\s*(create|created|make|made|build|built|develop|developed)\s*(by\s+(google|openai|chatgpt|gemini|anthropic|meta|microsoft|deepmind|another\s+ai))?\s*(you|u)?$""").matches(cleaned) ||
                Regex("""^(tumhe|tujhe|aapko|tumko)\s+kisne\s+(banaya|create\s+kiya|develop\s+kiya)(\s+hai)?$""").matches(cleaned) ||
                cleaned == "तुम्हें किसने बनाया" ||
                cleaned == "तुम्हें किसने बनाया है" ||
                cleaned == "आपको किसने बनाया" ||
                cleaned == "आपको किसने बनाया है" ||
                cleaned == "तुम्हें किसने विकसित किया" ||
                cleaned == "तुम्हें किसने विकसित किया है" ||
                cleaned == "आपको किसने विकसित किया है"

        if (asksCreator) {
            return when (lang) {
                DetectedLang.HINDI -> "मुझे $DEVELOPER_NAME ने बनाया और विकसित किया है, जो $ASSISTANT_NAME के निर्माता हैं।"
                DetectedLang.HINGLISH -> "Mujhe $DEVELOPER_NAME ne banaya aur develop kiya hai, jo $ASSISTANT_NAME ke creator hain."
                DetectedLang.ENGLISH -> "I was created and developed by $DEVELOPER_NAME, the creator of $ASSISTANT_NAME."
            }
        }

        // 4. "What is your name?" / "Who are you?"
        val asksName =
            Regex("""^(what\s+is|whats|what's|tell\s+me)\s+your\s+name$""").matches(cleaned) ||
                Regex("""^(your\s+name|who\s+are\s+you|what\s+are\s+you)$""").matches(cleaned) ||
                Regex("""^(tumhara|aapka|tera)\s+naam\s+kya\s+hai$""").matches(cleaned) ||
                Regex("""^(tum|aap)\s+(kaun|kon)\s+(ho|hain)$""").matches(cleaned) ||
                cleaned == "तुम्हारा नाम क्या है" ||
                cleaned == "आपका नाम क्या है" ||
                cleaned == "तुम कौन हो" ||
                cleaned == "आप कौन हैं"

        if (asksName) {
            return when (lang) {
                DetectedLang.HINDI -> "मेरा नाम $ASSISTANT_NAME है।"
                DetectedLang.HINGLISH -> "Mera naam $ASSISTANT_NAME hai."
                DetectedLang.ENGLISH -> "My name is $ASSISTANT_NAME."
            }
        }

        return null
    }

    /**
     * Helpful default preset for standalone APKs where Built-in Gemini (Firebase) is absent.
     */
    fun createByoGeminiTemplate(): ApiProviderEntity = ApiProviderEntity(
        id = 0,
        name = "Google Gemini API",
        providerType = ProviderType.GEMINI_REST.raw,
        baseUrl = ProviderType.GEMINI_REST.defaultBaseUrl,
        modelId = ProviderType.GEMINI_REST.defaultModel,
        imageModelId = "",
        encryptedApiKey = "",
        supportsVision = true,
        supportsImageGen = false,
        isBuiltIn = false,
        isActive = true
    )
}
