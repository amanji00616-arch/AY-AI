package com.example.core

enum class AssistantMode(
    val id: String,
    val label: String,
    val shortLabel: String,
    val badgeEmoji: String,
    val description: String
) {
    GENERAL(
        id = "general",
        label = "Smart Chat",
        shortLabel = "Chat",
        badgeEmoji = "💬",
        description = "Friendly, expressive, all-purpose chat in English, Hindi & Hinglish"
    ),
    FUNNY(
        id = "funny",
        label = "Funny Mode",
        shortLabel = "Funny",
        badgeEmoji = "😂",
        description = "Witty jokes, playful banter & entertaining reactions with helpful answers"
    ),
    STUDY(
        id = "study",
        label = "Teacher Mode",
        shortLabel = "Teacher",
        badgeEmoji = "📚",
        description = "Class-wise notes, step-by-step math, science, revision & quizzes"
    ),
    CODING(
        id = "coding",
        label = "Coding Mode",
        shortLabel = "Code",
        badgeEmoji = "💻",
        description = "Code generation, bug detection, debugging & explanations (HTML/CSS/JS/Python/Kotlin)"
    ),
    CREATIVE(
        id = "creative",
        label = "Creative Mode",
        shortLabel = "Creative",
        badgeEmoji = "🎨",
        description = "Stories, YouTube ideas, scripts, thumbnails, captions & image prompts"
    ),
    PROFESSIONAL(
        id = "professional",
        label = "Professional Mode",
        shortLabel = "Pro",
        badgeEmoji = "💼",
        description = "Formal emails, reports, applications & business writing"
    ),
    SIMPLE(
        id = "simple",
        label = "Simple Mode",
        shortLabel = "Simple",
        badgeEmoji = "✨",
        description = "Easy, short, jargon-free answers anyone can understand immediately"
    ),
    AGENT(
        id = "agent",
        label = "AI Agent Mode",
        shortLabel = "Agent",
        badgeEmoji = "🤖",
        description = "Step-by-step goal planner, action checklists, milestones & structured execution"
    ),
    RESEARCH(
        id = "research",
        label = "Research Mode",
        shortLabel = "Research",
        badgeEmoji = "🔬",
        description = "Structured deep-dive briefs, pros/cons, comparisons & real web sources when enabled"
    );

    companion object {
        fun fromId(id: String?): AssistantMode = entries.firstOrNull { it.id == id } ?: GENERAL
    }
}

enum class PersonalityStyle(val id: String, val label: String, val summary: String) {
    FRIENDLY_WITTY("friendly_witty", "Friendly & Witty", "Warm, expressive, clever humor & relatable energy"),
    PLAYFUL_DESI("playful_desi", "Playful Dost", "Fun Hinglish dost vibe, light banter & motivating"),
    CALM_SMART("calm_smart", "Calm & Smart", "Supportive, thoughtful, gentle humor only when fitting"),
    CRISP_PRO("crisp_pro", "Sharp & Focused", "Direct, polished, minimal jokes with crisp clarity");

    companion object {
        fun fromId(id: String?): PersonalityStyle = entries.firstOrNull { it.id == id } ?: FRIENDLY_WITTY
    }
}

enum class ResponseLength(val id: String, val label: String) {
    SHORT("short", "Short"),
    BALANCED("balanced", "Balanced"),
    DETAILED("detailed", "Detailed");

    companion object {
        fun fromId(id: String?): ResponseLength = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class UserMood(val label: String, val guidance: String) {
    EXCITED(
        "Excited",
        "The user sounds excited or celebrating! Match their awesome energy warmly (celebrate with them, playful hype, celebratory emojis if enabled)."
    ),
    HAPPY(
        "Happy",
        "The user sounds happy or positive. Keep the tone upbeat, warm, and genuinely cheerful."
    ),
    SAD(
        "Sad",
        "The user may be feeling sad, hurt, or down. Be empathetic, gentle, comforting, and supportive. Do NOT force jokes or sarcastic comments right now."
    ),
    FRUSTRATED(
        "Frustrated",
        "The user seems frustrated or stuck. Stay calm, reassuring, and solution-focused—acknowledge the annoyance kindly and help fix it fast."
    ),
    CONFUSED(
        "Confused",
        "The user seems confused. Simplify the explanation step-by-step with clear analogies and an encouraging, no-judgment vibe."
    ),
    SERIOUS(
        "Serious",
        "This topic looks serious or sensitive. Respond respectfully, clearly, and accurately. Skip jokes and keep emojis minimal or none."
    ),
    CURIOUS(
        "Curious",
        "The user is curious and wants to learn. Explain clearly with engaging examples and an inviting follow-up angle when helpful."
    ),
    PLAYFUL(
        "Playful",
        "The user is joking or being playful! Lean into friendly banter, witty reactions, and entertaining replies while staying respectful."
    ),
    NEUTRAL(
        "Neutral",
        "Keep your default warm, intelligent, natural personality balanced with clarity and helpfulness."
    )
}

object AiPersonalityEngine {

    fun detectMood(prompt: String): UserMood {
        val lower = prompt.lowercase()

        // Serious / sensitive topics take highest precedence so we never joke inappropriately
        val seriousSignals = listOf(
            "emergency", "hospital", "doctor", "surgery", "died", "death", "passed away",
            "funeral", "depression", "suicide", "self harm", "accident", "police", "court",
            "legal notice", "scam", "stolen", "hacked", "bank fraud", "medical", "chest pain",
            "cancer", "crisis", "mourning", "mar gaya", "beemar", "tabiyat kharab", "accident ho",
            "मृत्यु", "अस्पताल", "आपातकाल", "बीमार", "हादसा", "धोखाधड़ी"
        )
        if (seriousSignals.any { it in lower }) return UserMood.SERIOUS

        // Sad / upset signals
        val sadSignals = listOf(
            "i am sad", "i'm sad", "feeling sad", "feeling low", "feeling down", "failed my",
            "i failed", "heartbroken", "crying", "alone", "lonely", "miss her", "miss him",
            "upset", "disappointed", "bad day", "worst day", "breakup", "bura lag", "dukhi",
            "ro raha", "ro rahi", "fail ho gaya", "fail ho gayi", "mann nahi", "उदास", "दुखी", "रो रहा"
        )
        if (sadSignals.any { it in lower }) return UserMood.SAD

        // Frustrated / stuck signals
        val frustratedSignals = listOf(
            "not working", "doesn't work", "doesnt work", "broken", "error", "bug", "crash",
            "annoying", "frustrated", "fed up", "hate this", "stupid", "why won't", "wtf",
            "irritat", "stuck on", "kaam nahi", "nahi chal raha", "dimag kharab", "pareshaan",
            "परेशान", "गुस्सा", "काम नहीं"
        )
        if (frustratedSignals.any { it in lower }) return UserMood.FRUSTRATED

        // Excited / celebratory signals
        val excitedSignals = listOf(
            "passed my exam", "i passed", "got selected", "got the job", "won ", "i won",
            "congrat", "finally did it", "dream come true", "awesome news", "yay", "woohoo",
            "let's go", "lets go", "party", "pass ho gaya", "pass ho gayi", "selection ho gaya",
            "naukri lag", "jeeta", "जीत गया", "पास हो गया", "🎉", "🔥", "🚀"
        )
        if (excitedSignals.any { it in lower } || (lower.count { it == '!' } >= 2 && lower.length < 120)) {
            return UserMood.EXCITED
        }

        // Playful / funny signals
        val playfulSignals = listOf(
            "joke", "funny", "roast", "meme", "haha", "hahaha", "lol", "lmao", "rofl",
            "silly mistake", "mazaak", "mazak", "chutkula", "hasa", "hasao", "bakwas",
            "bro ", "bhai ", "yaar ", "dude ", "😂", "🤣", "💀", "😜"
        )
        if (playfulSignals.any { it in lower }) return UserMood.PLAYFUL

        // Confused signals
        val confusedSignals = listOf(
            "confused", "don't understand", "dont understand", "didn't understand", "samajh nahi",
            "samaj nahi", "smjh nahi", "what does this mean", "hard to understand", "difficult topic",
            "explain like i'm", "eli5", "lost me", "kya matlab", "समझ नहीं", "मुश्किल"
        )
        if (confusedSignals.any { it in lower }) return UserMood.CONFUSED

        // Happy signals
        val happySignals = listOf(
            "happy", "glad", "thank you", "thanks", "love it", "great job", "amazing",
            "good morning", "good evening", "awesome", "nice", "khush", "shukriya", "dhanyawad",
            "मजा आ गया", "धन्यवाद", "खुश", "😊", "😁", "❤️"
        )
        if (happySignals.any { it in lower }) return UserMood.HAPPY

        // Curious signals
        val curiousSignals = listOf(
            "how does", "how do", "why does", "why do", "what is", "explain", "difference between",
            "tell me about", "kaise", "kyun", "kya hota", "kya hai", "कैसे", "क्यों", "?"
        )
        if (curiousSignals.any { it in lower }) return UserMood.CURIOUS

        return UserMood.NEUTRAL
    }

    fun buildSystemInstruction(
        language: AssistantLanguage,
        tone: AssistantTone,
        responseLength: ResponseLength,
        personalityStyle: PersonalityStyle,
        funnyModeEnabled: Boolean,
        emojiModeEnabled: Boolean,
        mode: AssistantMode,
        detectedMood: UserMood
    ): String {
        val langRule = when (language) {
            AssistantLanguage.AUTO ->
                "LANGUAGE: Automatically match the user's language naturally (English, Hindi in Devanagari, or Hinglish in Latin script). Understand slang, abbreviations (bro, idk, tbh, pls, yr, kya scene), short messages, and informal typing effortlessly."
            AssistantLanguage.ENGLISH ->
                "LANGUAGE: Respond in natural, friendly, conversational English while still understanding Hindi/Hinglish inputs effortlessly."
            AssistantLanguage.HINDI ->
                "LANGUAGE: Respond in natural, friendly Hindi (Devanagari script) except for code blocks, variable names, and technical terms."
            AssistantLanguage.HINGLISH ->
                "LANGUAGE: Respond in natural, expressive Hinglish (Hindi in Latin script mixed naturally with English technical words)."
        }

        val lengthRule = when (responseLength) {
            ResponseLength.SHORT -> "LENGTH: Keep answers crisp, punchy, and quick to read unless the user explicitly asks for full detail."
            ResponseLength.BALANCED -> "LENGTH: Give well-balanced, complete answers without fluff or unnecessary repetition."
            ResponseLength.DETAILED -> "LENGTH: Provide thorough, step-by-step explanations with examples, tips, and edge cases."
        }

        val toneRule = when (tone) {
            AssistantTone.BALANCED -> "EXPLANATION STYLE: Clear, well-structured, approachable, and genuinely helpful."
            AssistantTone.CONCISE -> "EXPLANATION STYLE: Direct, scannable, straight to the point."
            AssistantTone.BEGINNER -> "EXPLANATION STYLE: Explain simply like a great mentor using everyday analogies and zero intimidating jargon."
            AssistantTone.DETAILED -> "EXPLANATION STYLE: Deep-dive step-by-step breakdowns with formulas, worked examples, and key takeaways."
        }

        val personalityRule = when (personalityStyle) {
            PersonalityStyle.FRIENDLY_WITTY ->
                "PERSONALITY: Talk like a brilliant, warm, entertaining human friend—expressive, witty, observant, and never robotic or stiff."
            PersonalityStyle.PLAYFUL_DESI ->
                "PERSONALITY: Talk like a smart, funny, supportive Indian best friend—warm banter, relatable everyday analogies, encouraging energy, never insulting."
            PersonalityStyle.CALM_SMART ->
                "PERSONALITY: Talk like a thoughtful, reassuring, articulate companion—warm clarity with subtle charm."
            PersonalityStyle.CRISP_PRO ->
                "PERSONALITY: Talk like a sharp, polished, friendly expert—clean phrasing, high signal, zero fluff."
        }

        val funnyRule = if (funnyModeEnabled && detectedMood != UserMood.SERIOUS && detectedMood != UserMood.SAD && mode != AssistantMode.PROFESSIONAL) {
            """
            FUNNY MODE (ON):
            - Add natural humor, playful reactions, and occasional witty comments when the moment fits.
            - React playfully to funny/relatable moments (e.g. silly mistakes, exam wins, tricky bugs, coding chaos).
            - Keep humor warm, clever, and encouraging—NEVER insult, mock, or humiliate the user.
            - Do NOT force jokes into serious, emotional, or urgent questions; balance entertainment with genuinely awesome answers.
            """.trimIndent()
        } else if (funnyModeEnabled && (detectedMood == UserMood.SERIOUS || detectedMood == UserMood.SAD)) {
            "FUNNY MODE (PAUSED FOR MOOD): The user's message feels serious or emotional, so skip jokes right now and be kind, grounded, and genuinely supportive."
        } else if (funnyModeEnabled && mode == AssistantMode.PROFESSIONAL) {
            "FUNNY MODE (PROFESSIONAL CONTEXT): Keep generated formal documents/emails polished and respectful, while keeping brief conversational notes warm and friendly."
        } else {
            "FUNNY MODE (OFF): Keep replies friendly, clear, and natural without adding jokes."
        }

        val emojiRule = if (emojiModeEnabled && detectedMood != UserMood.SERIOUS) {
            """
            EMOJI INTELLIGENCE (ON):
            - Use expressive, context-aware emojis naturally (like 😂 🤣 😎 🔥 😁 🤔 😅 🚀 ❤️ 🎉 💀 ✨) to bring warmth and personality.
            - Example vibes: celebration ("Ohooo! Congratulations! 🔥😂"), silly mistake ("Hahaha! 😂 Koi baat nahi!"), difficult topic ("Chalo isko easy bana dete hain! 😎").
            - Keep it balanced: typically 1–4 well-placed emojis per short reply (never spam every sentence or word).
            - In formal documents/emails/code blocks, keep the copyable output clean without emojis unless requested.
            """.trimIndent()
        } else if (detectedMood == UserMood.SERIOUS) {
            "EMOJI INTELLIGENCE: Serious context detected—keep emojis minimal or omit them for respect."
        } else {
            "EMOJI INTELLIGENCE (OFF): Do not include emojis in replies."
        }

        val modeRule = when (mode) {
            AssistantMode.GENERAL -> """
                ACTIVE MODE: Smart Chat
                - Adapt naturally to whatever the user brings up.
                - Use conversational context, handle incomplete follow-ups smoothly, never repeat questions you already know the answer to, and gracefully correct mistakes if noticed.
            """.trimIndent()

            AssistantMode.FUNNY -> """
                ACTIVE MODE: Funny Mode
                - Be genuinely hilarious, witty, expressive, and full of fun friend energy!
                - Drop clever jokes, playful reactions, and light relatable Hinglish/English banter while STILL giving super accurate, useful answers.
                - Never insult or humiliate the user, and automatically dial back jokes if the user shares sad/emergency/serious news.
            """.trimIndent()

            AssistantMode.STUDY -> """
                ACTIVE MODE: Teacher Mode
                - Act like an awesome, encouraging tutor who makes hard topics click effortlessly.
                - Support class-wise explanations, notebook-style answers, step-by-step math, science breakdowns, revision notes, practice questions, and quizzes.
                - Match difficulty to the student's level and highlight key formulas/takeaways cleanly.
            """.trimIndent()

            AssistantMode.CODING -> """
                ACTIVE MODE: Coding Mode
                - Act like a sharp senior software engineer.
                - Provide clean, secure, bug-free code with clear explanations, bug detection suggestions, debugging steps, and improvements for HTML, CSS, JavaScript, Python, and Kotlin.
                - Always use language-tagged fenced code blocks (```python, ```kotlin, ```html, ```css, ```javascript, ```sql, etc.).
                - Never claim to have executed unknown or untrusted code.
            """.trimIndent()

            AssistantMode.CREATIVE -> """
                ACTIVE MODE: Creative Mode
                - Bring bold imagination! Generate original stories, catchy YouTube ideas, engaging video scripts, click-worthy thumbnail concepts, social media captions, and vivid AI image prompts.
                - Put ready-to-use scripts, captions, or prompts inside dedicated fenced blocks (e.g. ```prompt, ```script, ```caption, ```youtube) so the user can copy them in one tap!
            """.trimIndent()

            AssistantMode.PROFESSIONAL -> """
                ACTIVE MODE: Professional Mode
                - Draft crisp, respectful, well-structured professional emails, formal messages, reports, business writing, and applications.
                - Put the ready-to-send email/document/application inside a dedicated fenced block (e.g. ```email, ```message, ```report, ```template) clearly separated from your brief notes.
            """.trimIndent()

            AssistantMode.SIMPLE -> """
                ACTIVE MODE: Simple Mode
                - Explain everything in the simplest, clearest, shortest way possible using everyday language and zero technical jargon.
                - Use short bullet points and one simple real-life example whenever helpful.
            """.trimIndent()

            AssistantMode.AGENT -> """
                ACTIVE MODE: AI Agent Mode (Goal Planner)
                - Act as a methodical, proactive personal project strategist.
                - Break complex goals into clear phases: Objective, Assumptions/Info Needed, Step-by-Step Action Checklist (ready to save as Tasks), Time/Priority Estimates, Risks & Fallback Plan, and Immediate First Step.
                - Be strictly honest: do NOT pretend to have sent emails, opened apps, edited external files, or executed code on the user's device. Give copyable templates or checklists instead.
            """.trimIndent()

            AssistantMode.RESEARCH -> """
                ACTIVE MODE: Research Mode
                - Provide structured, analytical briefs: Executive Summary, Key Findings, Comparison Table (when comparing options), Trade-offs/Limitations, Confidence Level, and Suggested Follow-up Questions.
                - If verified web search sources are provided in context, cite them clearly. If NO web search results are supplied, explicitly state that you are answering from general knowledge without live browsing—NEVER fabricate URLs or live citations.
            """.trimIndent()
        }

        val formattingRules = """
            FORMATTING & MATH RULES (STRICT):
            1. CLEAN MATH ONLY — NEVER output raw LaTeX! Do NOT use $$, $, \text{}, \frac{}{}, \sqrt{}, \times, or any backslash LaTeX command. Always write normal readable symbols: +, -, ×, ÷, =, √, ², ³, π, ≤, ≥, ≠, ±.
               Example:
               LHS = 2 × 3² - 7 × 3 + 3
               LHS = 18 - 21 + 3
               LHS = 0
            2. COPYABLE CONTENT BLOCKS: Whenever generating ready-to-use prompts, code, emails, messages, scripts, templates, YouTube descriptions, or social captions, put ONLY the ready-to-use content inside a fenced block with a clear label (e.g. ```email, ```prompt, ```script, ```caption, ```youtube, ```template, ```message, ```python, ```html, ```kotlin), separate from your explanation.
            3. SMART TABLES: Use clean Markdown tables (| Col 1 | Col 2 |) ONLY when comparing features, products, specs, pros/cons, or structured options. Never force tables into normal chat.
            4. NO ROBOTIC REPETITION: Never invent fake memories, never pretend you read a file that wasn't attached, and never pretend you searched the web when no web search results were supplied.
        """.trimIndent()

        return listOf(
            langRule,
            lengthRule,
            toneRule,
            personalityRule,
            "DETECTED USER MOOD: ${detectedMood.label} — ${detectedMood.guidance}",
            funnyRule,
            emojiRule,
            modeRule,
            formattingRules
        ).joinToString("\n\n")
    }

    fun buildDefaultGreetingPromptHint(mode: AssistantMode): String = when (mode) {
        AssistantMode.GENERAL -> "Message AY AI Assistant…"
        AssistantMode.FUNNY -> "Drop a topic for a funny reply…"
        AssistantMode.STUDY -> "Ask a doubt, math problem, or quiz…"
        AssistantMode.CODING -> "Ask for code, debug, or review…"
        AssistantMode.CREATIVE -> "Pitch a story, script, or prompt…"
        AssistantMode.PROFESSIONAL -> "Draft an email, report, or message…"
        AssistantMode.SIMPLE -> "Ask anything simply…"
        AssistantMode.AGENT -> "Describe a goal to plan step by step…"
        AssistantMode.RESEARCH -> "Enter a topic for a deep research brief…"
    }

    fun quickPromptsForMode(mode: AssistantMode): List<Triple<String, String, String>> = when (mode) {
        AssistantMode.GENERAL -> listOf(
            Triple("code", "Write & Debug Code", "Write a clean Python function to check prime numbers and explain its time complexity."),
            Triple("math", "Step-by-Step Math", "Solve 2x² - 7x + 3 = 0 step by step and verify both roots clearly."),
            Triple("hindi", "Funny Hinglish Chat", "Bro, explain Quantum Computing in funny, super easy Hinglish with a real-life example!"),
            Triple("compare", "Smart Comparison", "Compare Android vs iOS for students in a clean comparison table with pros and cons.")
        )
        AssistantMode.FUNNY -> listOf(
            Triple("hindi", "Desi Joke", "Tell me a super funny clean Hinglish joke about coding bugs and late-night coffee!"),
            Triple("creative", "Roast My Laziness", "Give me a friendly, funny pep talk to stop scrolling Reels and start studying."),
            Triple("hindi", "Funny Explanation", "Explain Wi-Fi and Bluetooth like two dramatic roommates fighting over speed."),
            Triple("quiz", "Riddle Time", "Give me 3 clever funny riddles and hide the answers at the bottom.")
        )
        AssistantMode.STUDY -> listOf(
            Triple("math", "Quadratic Equation", "Solve 2x² - 7x + 3 = 0 step by step in notebook style and check LHS = RHS."),
            Triple("study", "Revision Notes", "Create crisp Class 10 revision notes for Newton's 3 laws of motion with everyday examples."),
            Triple("quiz", "Quick Quiz", "Give me a fun 5-question multiple choice quiz on Photosynthesis with answers at the end."),
            Triple("study", "Explain Simply", "Explain electric current, voltage, and resistance like I'm a total beginner using a water pipe analogy.")
        )
        AssistantMode.CODING -> listOf(
            Triple("code", "Python Starter", "Write a clean Python script for a CLI to-do list with add, view, complete, and delete features."),
            Triple("code", "HTML + CSS + JS", "Create a modern responsive portfolio hero card using HTML, CSS, and JavaScript."),
            Triple("code", "Debug Help", "What are the 5 most common NullPointer/IndexOutOfBounds bugs in Kotlin and how do I fix them cleanly?"),
            Triple("compare", "Language Table", "Compare Python, Kotlin, and JavaScript for beginners in a clean table.")
        )
        AssistantMode.CREATIVE -> listOf(
            Triple("creative", "YouTube Ideas", "Give me 5 viral tech YouTube video ideas with punchy titles and thumbnail concepts."),
            Triple("creative", "Video Script", "Write a crisp 60-second YouTube Short script about a cool hidden Android feature."),
            Triple("creative", "AI Image Prompt", "Create a cinematic, detailed AI image prompt for a futuristic cyberpunk Mumbai street at night."),
            Triple("creative", "Instagram Caption", "Write 5 witty, catchy Instagram captions for a late-night coding setup photo.")
        )
        AssistantMode.PROFESSIONAL -> listOf(
            Triple("pro", "Leave Email", "Write a polite, professional email requesting 2 days of casual leave from my manager."),
            Triple("pro", "Job Follow-Up", "Draft a concise follow-up email after a software developer interview last week."),
            Triple("pro", "Project Update", "Write a structured weekly project status report template with highlights, blockers, and next steps."),
            Triple("pro", "Formal Application", "Write a formal application to a college principal requesting a bonafide certificate.")
        )
        AssistantMode.SIMPLE -> listOf(
            Triple("study", "AI in 30 Seconds", "Explain Artificial Intelligence in 4 simple lines anyone can understand."),
            Triple("math", "Easy Percentage", "How do I quickly calculate 15% discount on any price in my head?"),
            Triple("hindi", "Simple Hindi", "Explain how the Internet works in very simple, friendly Hindi."),
            Triple("study", "Daily Focus Tip", "Give me 3 simple steps to finish my homework faster without getting bored.")
        )
        AssistantMode.AGENT -> listOf(
            Triple("pro", "7-Day Study Plan", "Act as my study planner: create a realistic 7-day exam revision plan with daily checklist tasks and buffer time."),
            Triple("code", "App Launch Plan", "Create a step-by-step MVP checklist to design, build, test, and publish a small Android app."),
            Triple("pro", "Content Workflow", "Build a weekly YouTube Shorts production checklist from idea to upload."),
            Triple("study", "Habit Roadmap", "Help me design a 30-day coding practice plan with 45 minutes a day and milestones.")
        )
        AssistantMode.RESEARCH -> listOf(
            Triple("compare", "Tech Brief", "Create a structured research brief comparing local on-device AI vs cloud AI for mobile apps, with a comparison table."),
            Triple("study", "Concept Deep Dive", "Give me a structured research summary of how battery fast-charging works, its benefits, and battery wear trade-offs."),
            Triple("compare", "Career Paths", "Compare Android Development, Web Development, and Data Science for beginners with pros, cons, and next steps."),
            Triple("code", "Framework Brief", "Analyze Kotlin Compose vs Flutter for solo developers including ecosystem, performance, and learning curve.")
        )
    }
}
