package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AiPersonalityEngine
import com.example.core.AppAccentColor
import com.example.core.AppFontScale
import com.example.core.AppThemeMode
import com.example.core.AssistantLanguage
import com.example.core.AssistantMode
import com.example.core.AssistantTone
import com.example.core.AyIdentityHelper
import com.example.core.ChatBubbleStyle
import com.example.core.MathFormatter
import com.example.core.OfflineCalculator
import com.example.core.PersonalityStyle
import com.example.core.ResponseLength
import com.example.core.SmartDailyBrief
import com.example.core.TextFormatter
import com.example.core.UnitCategory
import com.example.core.UnitConverter
import com.example.core.UserMood
import com.example.data.local.AyDatabase
import com.example.data.local.ConversationEntity
import com.example.data.local.NoteEntity
import com.example.data.local.StudyKind
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import android.speech.RecognizerIntent
import com.example.core.ConnectionStatus
import com.example.data.voice.SpeechLang
import com.example.data.voice.SpeechPlaybackStatus
import com.example.data.voice.VoiceLanguageSegmenter
import com.example.data.voice.VoiceUiState
import com.example.data.voice.buildRecognizerIntent
import com.example.data.voice.extractPartialTranscript
import com.example.data.voice.isLanguagePackError
import com.example.data.voice.isRetryableNetworkOrServerError
import com.example.data.voice.normalizeMicRmsDb
import com.example.data.voice.resolveRecognizedTranscript
import com.example.ui.LiveVoicePhase
import com.example.ui.components.ContentSegment
import com.example.ui.components.OrbState
import com.example.ui.components.parseMarkdownSegments
import com.example.ui.components.resolveOrbState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
    assertTrue(
      "Expected FirebaseApp to initialize from google-services.json resources",
      com.example.core.ensureFirebaseInitialized(context)
    )
  }

  @Test
  fun `identity responses match english hindi and hinglish`() {
    assertEquals(
      "My name is AY AI Assistant.",
      AyIdentityHelper.matchDirectIdentityReply("What is your name?", AssistantLanguage.AUTO)
    )
    assertEquals(
      "My name is AY AI Assistant.",
      AyIdentityHelper.matchDirectIdentityReply("What's your name?", AssistantLanguage.AUTO)
    )
    val expectedEnCreator = "I was created and developed by Aman Yadav, the creator of AY AI Assistant."
    val expectedHiCreator = "मुझे Aman Yadav ने बनाया और विकसित किया है, जो AY AI Assistant के निर्माता हैं।"
    val expectedHinglishCreator = "Mujhe Aman Yadav ne banaya aur develop kiya hai, jo AY AI Assistant ke creator hain."

    assertEquals(
      expectedEnCreator,
      AyIdentityHelper.matchDirectIdentityReply("Who created you?", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedEnCreator,
      AyIdentityHelper.matchDirectIdentityReply("Who is your developer?", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedEnCreator,
      AyIdentityHelper.matchDirectIdentityReply("Who developed AY AI Assistant?", AssistantLanguage.AUTO)
    )

    // Hindi (Devanagari)
    assertEquals(
      "मेरा नाम AY AI Assistant है।",
      AyIdentityHelper.matchDirectIdentityReply("तुम्हारा नाम क्या है?", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedHiCreator,
      AyIdentityHelper.matchDirectIdentityReply("तुम्हें किसने बनाया?", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedHiCreator,
      AyIdentityHelper.matchDirectIdentityReply("तुम्हारा डेवलपर कौन है?", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedHiCreator,
      AyIdentityHelper.matchDirectIdentityReply("AY AI Assistant को किसने विकसित किया?", AssistantLanguage.AUTO)
    )

    // Hinglish
    assertEquals(
      "Mera naam AY AI Assistant hai.",
      AyIdentityHelper.matchDirectIdentityReply("tumhara naam kya hai", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedHinglishCreator,
      AyIdentityHelper.matchDirectIdentityReply("tumhe kisne banaya", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedHinglishCreator,
      AyIdentityHelper.matchDirectIdentityReply("tumhara developer kaun hai", AssistantLanguage.AUTO)
    )
    assertEquals(
      expectedHinglishCreator,
      AyIdentityHelper.matchDirectIdentityReply("AY AI Assistant ko kisne banaya", AssistantLanguage.AUTO)
    )

    // Non-identity prompts pass through normally
    assertNull(AyIdentityHelper.matchDirectIdentityReply("Who created Python?", AssistantLanguage.AUTO))
    assertNull(AyIdentityHelper.matchDirectIdentityReply("Who developed Linux?", AssistantLanguage.AUTO))
    assertNull(AyIdentityHelper.matchDirectIdentityReply("What is your favorite movie?", AssistantLanguage.AUTO))
  }

  @Test
  fun `math formatter cleans raw latex while keeping currency safe`() {
    val block = MathFormatter.cleanLatexToReadable("""$$\text{LHS} = 2(3)^2 - 7(3) + 3$$""")
    assertEquals("LHS = 2 × 3² - 7 × 3 + 3", block)

    val frac = MathFormatter.cleanLatexToReadable("""$\frac{a+b}{2} = \sqrt{16}$""")
    assertEquals("(a+b) ÷ 2 = √16", frac)

    val currency = MathFormatter.cleanLatexToReadable("The phone costs $200 to $350 today.")
    assertEquals("The phone costs $200 to $350 today.", currency)
  }

  @Test
  fun `math formatter handles live voice latex examples streaming and fallbacks`() {
    // Exact tokens reported by the user in Live Voice
    assertEquals("Volume", MathFormatter.cleanLatexToReadable("""$\text{Volume}$"""))
    assertEquals("4 ÷ 3", MathFormatter.cleanLatexToReadable("""\frac{4}{3}"""))
    assertEquals("×", MathFormatter.cleanLatexToReadable("""\times"""))
    assertEquals("cm³", MathFormatter.cleanLatexToReadable("""\text{ cm}^3"""))
    assertEquals("cm³", MathFormatter.cleanLatexToReadable("""$ \text{ cm}^3 $"""))
    assertEquals("1436.76 cm³", MathFormatter.cleanLatexToReadable("""1436.76$ \text{ cm}^3 $"""))

    // Combined tightly packed formula without spaces
    val tight = MathFormatter.cleanLatexToReadable("""$\text{Volume}\frac{4}{3}\times\pi r^3$""")
    assertEquals("Volume 4 ÷ 3 × π r³", tight)

    // Unclosed streaming delimiters and trailing lone "$"
    assertEquals("Volume", MathFormatter.cleanLatexToReadable("""$\text{Volume}"""))
    assertEquals("100 cm³", MathFormatter.cleanLatexToReadable("""100\text{ cm}^3$"""))
    assertEquals("4 ÷ 3 × 25", MathFormatter.cleanLatexToReadable("""$$\frac{4}{3} \times 25"""))

    // Division, square root, powers, unknown commands, escaped dollar currency
    assertEquals("10 ÷ 2 = 5 and √25 = 5", MathFormatter.cleanLatexToReadable("""$10 \div 2 = 5$ and $\sqrt{25} = 5$"""))
    assertEquals("abc", MathFormatter.cleanLatexToReadable("""\customcmd{abc}"""))
    assertEquals("Price is $50 only", MathFormatter.cleanLatexToReadable("""Price is \$50 only"""))

    // Full step-by-step Hinglish sphere volume solution parsed for RichMessageBody
    val stepByStep = """
      **Sphere ka Volume Formula:**
      $$\text{Volume} = \frac{4}{3} \times \pi \times r^3$$

      **Values put karenge:**
      1. ${'$'}r = 7\text{ cm}$
      2. $\text{Volume} = \frac{4}{3} \times \frac{22}{7} \times (7)^3$
      3. Final answer: $1437.33\text{ cm}^3$
    """.trimIndent()

    val segments = parseMarkdownSegments(stepByStep)
    assertTrue(segments.any { it is ContentSegment.TextBlock })
    val renderedText = segments.filterIsInstance<ContentSegment.TextBlock>().joinToString("\n") { it.text }
    assertTrue("Heading should remain for bold rendering", renderedText.contains("**Values put karenge:**"))
    assertTrue("Fraction should be converted cleanly", renderedText.contains("4 ÷ 3"))
    assertTrue("Power should be superscripted", renderedText.contains("cm³"))
    assertTrue("Line breaks and numbered steps must remain", renderedText.contains("1. ") && renderedText.contains("2. ") && renderedText.contains("3. "))
    assertFalse("No raw \\frac left", renderedText.contains("\\frac"))
    assertFalse("No raw \\text left", renderedText.contains("\\text"))
    assertFalse("No raw \\times left", renderedText.contains("\\times"))
    assertFalse("No raw \\div left", renderedText.contains("\\div"))
    assertFalse("No stray math $ left", renderedText.contains("$"))
  }

  @Test
  fun `personality engine detects moods and honors funny and emoji toggles`() {
    assertEquals(UserMood.EXCITED, AiPersonalityEngine.detectMood("Bro, I passed my exam!"))
    assertEquals(UserMood.PLAYFUL, AiPersonalityEngine.detectMood("I made a silly mistake lol"))
    assertEquals(UserMood.SAD, AiPersonalityEngine.detectMood("I am feeling sad today"))
    assertEquals(UserMood.SERIOUS, AiPersonalityEngine.detectMood("Emergency! Someone had an accident."))
    assertEquals(UserMood.FRUSTRATED, AiPersonalityEngine.detectMood("This code error is not working!"))
    assertEquals(UserMood.CONFUSED, AiPersonalityEngine.detectMood("I don't understand this difficult topic"))

    val funPrompt = AiPersonalityEngine.buildSystemInstruction(
      language = AssistantLanguage.AUTO,
      tone = AssistantTone.BALANCED,
      responseLength = ResponseLength.BALANCED,
      personalityStyle = PersonalityStyle.FRIENDLY_WITTY,
      funnyModeEnabled = true,
      emojiModeEnabled = true,
      mode = AssistantMode.STUDY,
      detectedMood = UserMood.CURIOUS
    )
    assertTrue(funPrompt.contains("FUNNY MODE (ON)"))
    assertTrue(funPrompt.contains("EMOJI INTELLIGENCE (ON)"))
    assertTrue(funPrompt.contains("Teacher Mode"))

    val seriousPrompt = AiPersonalityEngine.buildSystemInstruction(
      language = AssistantLanguage.ENGLISH,
      tone = AssistantTone.BALANCED,
      responseLength = ResponseLength.SHORT,
      personalityStyle = PersonalityStyle.FRIENDLY_WITTY,
      funnyModeEnabled = true,
      emojiModeEnabled = true,
      mode = AssistantMode.GENERAL,
      detectedMood = UserMood.SERIOUS
    )
    assertTrue(seriousPrompt.contains("PAUSED FOR MOOD"))
    assertFalse(seriousPrompt.contains("FUNNY MODE (ON)"))
  }

  @Test
  fun `markdown segment parser separates text table copyable block and code`() {
    val sample = """
      Here is a quick comparison:

      | OS | Best For |
      | --- | --- |
      | Android | Customization |
      | iOS | Simplicity |

      ```email
      Subject: Leave Request
      Hello Sir, I need 2 days leave.
      ```

      ```python
      def add(a, b):
          return a + b
      ```
    """.trimIndent()

    val segments = parseMarkdownSegments(sample)
    assertTrue(segments.any { it is ContentSegment.TextBlock })
    val table = segments.filterIsInstance<ContentSegment.TableBlock>().firstOrNull()
    assertEquals(listOf("OS", "Best For"), table?.headers)
    assertEquals(2, table?.rows?.size)
    val email = segments.filterIsInstance<ContentSegment.CopyableContentBlock>().firstOrNull()
    assertEquals("Email", email?.label)
    assertTrue(email?.content?.contains("Leave Request") == true)
    val code = segments.filterIsInstance<ContentSegment.CodeBlock>().firstOrNull()
    assertEquals("python", code?.language)
  }

  @Test
  fun `voice language segmenter splits hindi english and hinglish without translating`() {
    val mixed = VoiceLanguageSegmenter.segment("भाई, आपका AI Assistant अब Ready है!")
    assertEquals(5, mixed.size)
    assertEquals(SpeechLang.HINDI, mixed[0].lang)
    assertEquals("भाई, आपका", mixed[0].text)
    assertEquals(SpeechLang.ENGLISH, mixed[1].lang)
    assertEquals("AI Assistant", mixed[1].text)
    assertEquals(SpeechLang.HINDI, mixed[2].lang)
    assertEquals("अब", mixed[2].text)
    assertEquals(SpeechLang.ENGLISH, mixed[3].lang)
    assertEquals("Ready", mixed[3].text)
    assertEquals(SpeechLang.HINDI, mixed[4].lang)
    assertEquals("है!", mixed[4].text)

    val pureHindi = VoiceLanguageSegmenter.segment("नमस्ते! आज हम विज्ञान पढ़ेंगे।")
    assertTrue(pureHindi.all { it.lang == SpeechLang.HINDI })

    val pureEnglish = VoiceLanguageSegmenter.segment("Kotlin coroutines make asynchronous code clean and readable.")
    assertTrue(pureEnglish.all { it.lang == SpeechLang.ENGLISH })

    val romanHinglish = VoiceLanguageSegmenter.segment("Bhai yeh topic bahut easy hai aur maza aa gaya")
    assertTrue(romanHinglish.isNotEmpty())
    assertEquals(SpeechLang.HINDI, romanHinglish.first().lang)

    val cleaned = VoiceLanguageSegmenter.cleanTextForSpeech("Hello 😂 **world** ```kotlin\nval x = 1\n``` $\\frac{1}{2}$")
    assertFalse("Emojis should be stripped for TTS", cleaned.contains("😂"))
    assertFalse("Markdown stars should be stripped", cleaned.contains("**"))
    assertTrue("Code block should be summarized cleanly", cleaned.contains("Code block available on screen"))
  }

  @Test
  fun `offline calculator evaluates safe expressions and catches errors`() {
    assertEquals("14", OfflineCalculator.evaluate("2 + 3 × 4").formatted)
    assertEquals("20", OfflineCalculator.evaluate("(2 + 3) * 4").formatted)
    assertEquals("5", OfflineCalculator.evaluate("20 ÷ 4").formatted)
    assertEquals("0.25", OfflineCalculator.evaluate("25%").formatted)
    assertEquals("8", OfflineCalculator.evaluate("2^3").formatted)
    assertEquals("4", OfflineCalculator.evaluate("sqrt(16)").formatted)
    assertEquals("0.5", OfflineCalculator.evaluate("sin(30)").formatted)
    assertTrue(OfflineCalculator.evaluate("pi").formatted.startsWith("3.14159"))

    val divZero = OfflineCalculator.evaluate("10 / 0")
    assertFalse(divZero.success)
    assertEquals("Cannot divide by zero", divZero.error)

    val negSqrt = OfflineCalculator.evaluate("sqrt(-4)")
    assertFalse(negSqrt.success)
    assertEquals("Square root of negative number", negSqrt.error)
  }

  @Test
  fun `all personality modes generate distinct system instructions`() {
    val modeChecks = mapOf(
      AssistantMode.GENERAL to "Smart Chat",
      AssistantMode.FUNNY to "Funny Mode",
      AssistantMode.STUDY to "Teacher Mode",
      AssistantMode.CODING to "Coding Mode",
      AssistantMode.CREATIVE to "Creative Mode",
      AssistantMode.PROFESSIONAL to "Professional Mode",
      AssistantMode.SIMPLE to "Simple Mode",
      AssistantMode.AGENT to "AI Agent Mode",
      AssistantMode.RESEARCH to "Research Mode"
    )
    modeChecks.forEach { (mode, expectedLabel) ->
      val prompt = AiPersonalityEngine.buildSystemInstruction(
        language = AssistantLanguage.AUTO,
        tone = AssistantTone.BALANCED,
        responseLength = ResponseLength.BALANCED,
        personalityStyle = PersonalityStyle.FRIENDLY_WITTY,
        funnyModeEnabled = true,
        emojiModeEnabled = true,
        mode = mode,
        detectedMood = UserMood.CURIOUS
      )
      assertTrue("Expected $expectedLabel in prompt for $mode", prompt.contains("ACTIVE MODE: $expectedLabel"))
    }
  }

  @Test
  fun `room v2 persists tasks and notes crud operations`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AyDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.ayDao()
      val taskId = dao.insertTask(
        TaskEntity(
          title = "Revise Physics",
          description = "Newton laws",
          category = TaskCategory.STUDY.raw,
          priority = TaskPriority.HIGH.raw,
          dueAtMillis = System.currentTimeMillis() + 3_600_000L,
          reminderEnabled = true
        )
      )
      val tasks = dao.observeTasks().first()
      assertEquals(1, tasks.size)
      assertEquals("Revise Physics", tasks.first().title)

      dao.updateTask(tasks.first().copy(isCompleted = true))
      assertTrue(dao.observeTasks().first().first().isCompleted)

      dao.deleteTask(tasks.first().copy(id = taskId))
      assertTrue(dao.observeTasks().first().isEmpty())

      val noteId = dao.insertNote(
        NoteEntity(
          title = "Project Idea",
          content = "Build offline study planner",
          category = "Study",
          isPinned = true
        )
      )
      val notes = dao.observeNotes().first()
      assertEquals(1, notes.size)
      assertTrue(notes.first().isPinned)

      dao.updateNote(notes.first().copy(title = "Updated Idea"))
      assertEquals("Updated Idea", dao.observeNotes().first().first().title)

      dao.deleteNote(notes.first().copy(id = noteId))
      assertTrue(dao.observeNotes().first().isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun `unit converter handles length temperature data speed and invalid inputs`() {
    val kmToM = UnitConverter.convert(UnitCategory.LENGTH, 2.5, "km", "m")
    assertEquals("2500", UnitConverter.format(kmToM!!))

    val cToF = UnitConverter.convert(UnitCategory.TEMPERATURE, 100.0, "C", "F")
    assertEquals("212", UnitConverter.format(cToF!!))

    val kToC = UnitConverter.convert(UnitCategory.TEMPERATURE, 273.15, "K", "C")
    assertEquals("0", UnitConverter.format(kToC!!))

    val gbToMb = UnitConverter.convert(UnitCategory.DATA, 1.0, "GB", "MB")
    assertEquals("1024", UnitConverter.format(gbToMb!!))

    val kmhToMs = UnitConverter.convert(UnitCategory.SPEED, 36.0, "kmh", "ms")
    assertEquals("10", UnitConverter.format(kmhToMs!!))

    assertNull(UnitConverter.convert(UnitCategory.LENGTH, Double.NaN, "m", "km"))
    assertNull(UnitConverter.convert(UnitCategory.WEIGHT, 1.0, "unknown", "kg"))
  }

  @Test
  fun `text formatter analyzes stats and transforms text cleanly`() {
    val sample = "  hello   world\nhello world\nsecond   line  "
    val stats = TextFormatter.analyze(sample)
    assertEquals(6, stats.words)
    assertEquals(3, stats.lines)
    assertTrue(stats.readingMinutes >= 1)

    assertEquals("Hello World", TextFormatter.toTitleCase("hELLo wORld"))
    assertEquals("Hello. World!", TextFormatter.toSentenceCase("HELLO. wORLD!"))
    assertEquals("hello world\nhello world\nsecond line", TextFormatter.cleanWhitespace(sample))
    assertEquals("• alpha\n• beta", TextFormatter.toBulletList("- alpha\n* beta"))
    assertEquals("one\ntwo", TextFormatter.removeDuplicates("one\none\ntwo\n"))
  }

  @Test
  fun `smart daily brief summarizes real local data honestly`() {
    val now = 1_735_725_600_000L // fixed timestamp
    val tasks = listOf(
      TaskEntity(title = "Ship build", description = "", category = TaskCategory.PROJECT.raw, priority = TaskPriority.HIGH.raw, dueAtMillis = now + 3_600_000L, reminderEnabled = false),
      TaskEntity(title = "Done task", description = "", category = TaskCategory.PERSONAL.raw, priority = TaskPriority.LOW.raw, dueAtMillis = null, reminderEnabled = false, isCompleted = true)
    )
    val notes = listOf(
      NoteEntity(title = "Pinned", content = "Important note", category = "General", isPinned = true)
    )
    val studies = listOf(
      StudySessionEntity(subject = "Math", topic = "Calculus", kind = StudyKind.REVISION.raw, durationMinutes = 45)
    )

    val brief = SmartDailyBrief.build(
      userName = "Aman",
      tasks = tasks,
      notes = notes,
      studySessions = studies,
      nowMillis = now
    )
    assertTrue(brief.greeting.contains("Aman"))
    assertEquals(1, brief.pendingTasksCount)
    assertEquals(1, brief.highPriorityCount)
    assertEquals(1, brief.dueTodayCount)
    assertEquals(1, brief.activeStudyCount)
    assertEquals(1, brief.pinnedNotesCount)
    assertTrue(brief.highlights.any { it.contains("45 min") })

    val emptyBrief = SmartDailyBrief.build("", emptyList(), emptyList(), emptyList(), nowMillis = now)
    assertEquals(0, emptyBrief.pendingTasksCount)
    assertTrue(emptyBrief.highlights.isEmpty())
    assertTrue(emptyBrief.headline.contains("wide open"))
  }

  @Test
  fun `room v3 supports conversation archiving and study planner crud`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AyDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.ayDao()
      val convId = dao.insertConversation(ConversationEntity(title = "Study Chat"))
      assertEquals(1, dao.observeConversations().first().size)
      assertTrue(dao.observeArchivedConversations().first().isEmpty())

      dao.setConversationArchived(convId, true)
      assertTrue(dao.observeConversations().first().isEmpty())
      assertEquals(1, dao.observeArchivedConversations().first().size)

      dao.setConversationArchived(convId, false)
      assertEquals(1, dao.observeConversations().first().size)

      val studyId = dao.insertStudySession(
        StudySessionEntity(
          subject = "Physics",
          topic = "Optics",
          kind = StudyKind.HOMEWORK.raw,
          durationMinutes = 30
        )
      )
      val sessions = dao.observeStudySessions().first()
      assertEquals(1, sessions.size)
      assertEquals("Physics", sessions.first().subject)

      dao.updateStudySession(sessions.first().copy(isCompleted = true))
      assertTrue(dao.observeStudySessions().first().first().isCompleted)

      dao.deleteStudySession(sessions.first().copy(id = studyId))
      assertTrue(dao.observeStudySessions().first().isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun `personalization enums resolve safely with defaults`() {
    assertEquals(AppAccentColor.ELECTRIC_BLUE, AppAccentColor.fromId("missing"))
    assertEquals(AppAccentColor.CYBER_PURPLE, AppAccentColor.fromId(AppAccentColor.CYBER_PURPLE.id))
    assertEquals(AppFontScale.NORMAL, AppFontScale.fromId("missing"))
    assertEquals(AppFontScale.LARGE, AppFontScale.fromId(AppFontScale.LARGE.id))
    assertEquals(ChatBubbleStyle.GLASS, ChatBubbleStyle.fromId("missing"))
    assertEquals(ChatBubbleStyle.COMPACT, ChatBubbleStyle.fromId(ChatBubbleStyle.COMPACT.id))
  }

  @Test
  fun `galaxy theme presets resolve all seven modes and legacy ids`() {
    assertEquals(7, AppThemeMode.entries.size)
    assertEquals(AppThemeMode.GALAXY_FUSION, AppThemeMode.fromId("deep_navy"))
    assertEquals(AppThemeMode.CYBER_NIGHT, AppThemeMode.fromId("oled_black"))
    assertEquals(AppThemeMode.CLEAN_LIGHT, AppThemeMode.fromId("light_ice"))
    assertEquals(AppThemeMode.GALAXY_FUSION, AppThemeMode.fromId("unknown"))

    AppThemeMode.entries.forEach { mode ->
      val tokens = com.example.ui.theme.galaxyTokensFor(mode)
      assertEquals(mode, tokens.mode)
      assertEquals(mode == AppThemeMode.CLEAN_LIGHT, tokens.isLight)
      assertTrue("Preset ${mode.label} needs hero gradient", tokens.heroGradient.size >= 2)
      assertTrue("Preset ${mode.label} needs 4 preview swatches", tokens.previewSwatches.size == 4)
    }

    assertEquals(0xFF2563FF.toInt(), com.example.ui.theme.ElectricBlue.hashCode().let { 0xFF2563FF.toInt() })
    assertEquals(androidx.compose.ui.graphics.Color(0xFF2563FF), com.example.ui.theme.ElectricBlue)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF803BFF), com.example.ui.theme.RoyalPurple)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF00E5FF), com.example.ui.theme.GalaxyCyan)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFFF4FA3), com.example.ui.theme.NeonPink)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF20D6C2), com.example.ui.theme.GalaxyTeal)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFFFC857), com.example.ui.theme.SoftGold)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF080D20), com.example.ui.theme.MidnightNavy)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFF5F7FF), com.example.ui.theme.SoftWhite)

    // Default theme uses pure black background and clean label
    assertEquals("Pure Black", AppThemeMode.GALAXY_FUSION.label)
    val defaultTokens = com.example.ui.theme.galaxyTokensFor(AppThemeMode.GALAXY_FUSION)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), defaultTokens.canvasTop)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), defaultTokens.canvasMid)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), defaultTokens.canvasBottom)
  }

  @Test
  fun `orb states include offline and low data mode persists`() {
    val states = com.example.ui.components.OrbState.entries
    assertTrue(states.contains(com.example.ui.components.OrbState.IDLE))
    assertTrue(states.contains(com.example.ui.components.OrbState.LISTENING))
    assertTrue(states.contains(com.example.ui.components.OrbState.THINKING))
    assertTrue(states.contains(com.example.ui.components.OrbState.SPEAKING))
    assertTrue(states.contains(com.example.ui.components.OrbState.ERROR))
    assertTrue(states.contains(com.example.ui.components.OrbState.OFFLINE))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = com.example.core.AppPrefs(context)
    prefs.lowDataMode = true
    assertTrue(prefs.lowDataMode)
    prefs.lowDataMode = false
    assertFalse(prefs.lowDataMode)
  }

  @Test
  fun `backup json round trip restores user data without exporting api keys`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AyDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.ayDao()
      val prefs = com.example.core.AppPrefs(context)
      val repo = com.example.data.repository.AyRepository(context, dao, prefs)

      // Seed user data + a sensitive API provider entry
      val convId = dao.insertConversation(ConversationEntity(title = "Math Help"))
      dao.insertMessage(
        com.example.data.local.MessageEntity(
          conversationId = convId,
          role = "user",
          text = "Solve 2x + 3 = 7"
        )
      )
      dao.insertMemory(
        com.example.data.local.MemoryEntity(content = "Prefers Hinglish study tips")
      )
      dao.insertTask(TaskEntity(title = "Revise Chapter 4"))
      dao.insertNote(NoteEntity(title = "Formulas", content = "V = I * R"))
      dao.insertStudySession(StudySessionEntity(subject = "Physics", topic = "Electricity"))
      dao.insertProvider(
        com.example.data.local.ApiProviderEntity(
          name = "Secret Provider",
          providerType = "openai_compatible",
          baseUrl = "https://api.example.com/v1",
          modelId = "gpt-test",
          encryptedApiKey = "TOP_SECRET_ENC_VALUE_12345"
        )
      )

      val backupJson = repo.exportBackupJson()
      assertFalse("API key must NEVER appear in backup JSON", backupJson.contains("TOP_SECRET_ENC_VALUE_12345"))
      assertFalse("Provider secrets must NEVER appear in backup JSON", backupJson.contains("encryptedApiKey"))
      assertTrue(backupJson.contains("Math Help"))
      assertTrue(backupJson.contains("V = I * R"))

      // Invalid JSON fails gracefully
      val badResult = repo.importBackupJson("not valid json {{{")
      assertTrue(badResult.isFailure)

      // Wipe & restore into clean DB
      dao.deleteAllConversations()
      dao.deleteAllMemories()
      dao.deleteAllTasks()
      dao.deleteAllNotes()
      dao.deleteAllStudySessions()

      val restore = repo.importBackupJson(backupJson).getOrThrow()
      assertEquals(1, restore.conversations)
      assertEquals(1, restore.messages)
      assertEquals(1, restore.memories)
      assertEquals(1, restore.tasks)
      assertEquals(1, restore.notes)
      assertEquals(1, restore.studySessions)
      assertEquals("Math Help", dao.getAllConversations().first().title)
      assertEquals("Solve 2x + 3 = 7", dao.getAllMessages().first().text)
    } finally {
      db.close()
    }
  }

  @Test
  fun `resolveRecognizedTranscript prefers final and recovers partial fallback`() {
    assertEquals(
      "Hello Aman",
      resolveRecognizedTranscript(listOf("  Hello Aman  ", "alt"), "hello partial")
    )
    assertEquals(
      "Namaste dosto",
      resolveRecognizedTranscript(emptyList(), "  Namaste dosto  ")
    )
    assertEquals(
      "Aaj mausam kaisa hai",
      resolveRecognizedTranscript(null, "Aaj mausam kaisa hai")
    )
    assertEquals(
      "Recovered after blank final",
      resolveRecognizedTranscript(listOf("   ", ""), "Recovered after blank final")
    )
    assertEquals(
      "",
      resolveRecognizedTranscript(emptyList(), "   ")
    )
  }

  @Test
  fun `buildRecognizerIntent configures language partial results and natural pauses`() {
    val intent = buildRecognizerIntent("hi-IN")
    assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
    assertEquals(
      RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
      intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL)
    )
    assertEquals("hi-IN", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
    assertEquals("hi-IN", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE))
    assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
    assertEquals(3, intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 0))
    assertEquals(1500L, intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 0L))
    assertEquals(2200L, intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 0L))
    assertEquals(3000L, intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 0L))
  }

  @Test
  fun `resolveOrbState maps all six states accurately and VoiceUiState defaults cleanly`() {
    val defaults = VoiceUiState()
    assertFalse(defaults.isFinalizingSpeech)
    assertEquals("", defaults.lastFinalTranscript)
    assertFalse(defaults.isListening)

    // OFFLINE takes top priority
    assertEquals(
      OrbState.OFFLINE,
      resolveOrbState(
        isOnline = false,
        voiceState = VoiceUiState(isListening = true),
        isGenerating = true,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )
    assertEquals(
      OrbState.OFFLINE,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.OFFLINE
      )
    )

    // LISTENING
    assertEquals(
      OrbState.LISTENING,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(isListening = true),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )

    // THINKING (finalizing speech, generating, searching web)
    assertEquals(
      OrbState.THINKING,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(isFinalizingSpeech = true),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )
    assertEquals(
      OrbState.THINKING,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(),
        isGenerating = true,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )

    // SPEAKING
    assertEquals(
      OrbState.SPEAKING,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(ttsStatus = SpeechPlaybackStatus.PLAYING),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )

    // ERROR (STT error, API error, last assistant error)
    assertEquals(
      OrbState.ERROR,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(sttError = "Microphone permission required"),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )
    assertEquals(
      OrbState.ERROR,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE,
        lastAssistantIsError = true
      )
    )

    // IDLE
    assertEquals(
      OrbState.IDLE,
      resolveOrbState(
        isOnline = true,
        voiceState = VoiceUiState(),
        isGenerating = false,
        isSearchingWeb = false,
        connectionStatus = ConnectionStatus.ONLINE
      )
    )
  }

  @Test
  fun `live voice rms normalization partial unstable extraction and error classifiers work`() {
    assertEquals(0f, normalizeMicRmsDb(Float.NaN), 0.001f)
    assertEquals(0f, normalizeMicRmsDb(Float.POSITIVE_INFINITY), 0.001f)
    assertEquals(0f, normalizeMicRmsDb(-5f), 0.001f)
    assertTrue(normalizeMicRmsDb(3.5f) in 0.45f..0.55f)
    assertEquals(1f, normalizeMicRmsDb(15f), 0.001f)

    assertEquals("", extractPartialTranscript(null))
    val primaryOnly = android.os.Bundle().apply {
      putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("  Hello AY  "))
    }
    assertEquals("Hello AY", extractPartialTranscript(primaryOnly))

    val unstableOnly = android.os.Bundle().apply {
      putStringArrayList("android.speech.extra.UNSTABLE_TEXT", arrayListOf("kaise ho"))
    }
    assertEquals("kaise ho", extractPartialTranscript(unstableOnly))

    val combined = android.os.Bundle().apply {
      putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("Hello"))
      putStringArrayList("android.speech.extra.UNSTABLE_TEXT", arrayListOf("brother"))
    }
    assertEquals("Hello brother", extractPartialTranscript(combined))

    assertTrue(isLanguagePackError(12))
    assertTrue(isLanguagePackError(13))
    assertFalse(isLanguagePackError(android.speech.SpeechRecognizer.ERROR_NO_MATCH))

    assertTrue(isRetryableNetworkOrServerError(android.speech.SpeechRecognizer.ERROR_NETWORK))
    assertTrue(isRetryableNetworkOrServerError(android.speech.SpeechRecognizer.ERROR_NETWORK_TIMEOUT))
    assertTrue(isRetryableNetworkOrServerError(android.speech.SpeechRecognizer.ERROR_SERVER))
    assertFalse(isRetryableNetworkOrServerError(android.speech.SpeechRecognizer.ERROR_AUDIO))

    val customIntent = buildRecognizerIntent(
      languageTag = "en-IN",
      callingPackage = "com.aistudio.ayassistant.kxvqrm",
      enableAutoDetect = true
    )
    assertEquals("com.aistudio.ayassistant.kxvqrm", customIntent.getStringExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE))
    assertEquals("en-IN", customIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))

    assertTrue(LiveVoicePhase.entries.contains(LiveVoicePhase.LISTENING))
    assertTrue(LiveVoicePhase.entries.contains(LiveVoicePhase.PROCESSING))
    assertTrue(LiveVoicePhase.entries.contains(LiveVoicePhase.AI_SPEAKING))
    assertTrue(LiveVoicePhase.entries.contains(LiveVoicePhase.READY_NEXT))
    assertTrue(LiveVoicePhase.entries.contains(LiveVoicePhase.ERROR))
    assertTrue(LiveVoicePhase.entries.contains(LiveVoicePhase.OFFLINE))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = com.example.core.AppPrefs(context)
    assertTrue("Continuous Live Voice should default to enabled", prefs.continuousLiveVoiceEnabled)
    prefs.continuousLiveVoiceEnabled = false
    assertFalse(prefs.continuousLiveVoiceEnabled)
    prefs.continuousLiveVoiceEnabled = true
    assertTrue(prefs.continuousLiveVoiceEnabled)
  }

  @Test
  fun `app ui language defaults to english and persists cleanly without changing voice gender`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = com.example.core.AppPrefs(context)
    prefs.clearAllSecretsAndSettings()

    // Default must be English
    assertEquals(com.example.core.AppUiLanguage.ENGLISH, prefs.uiLanguage)
    assertEquals("Image Studio", com.example.core.appStringsFor(prefs.uiLanguage).imageStudioTitle)
    assertEquals("Generate Image", com.example.core.appStringsFor(prefs.uiLanguage).generateImageTab)
    assertEquals("Edit Image", com.example.core.appStringsFor(prefs.uiLanguage).editImageTab)
    assertEquals("Take Photo", com.example.core.appStringsFor(prefs.uiLanguage).takePhoto)
    assertEquals("Choose from Gallery", com.example.core.appStringsFor(prefs.uiLanguage).chooseFromGallery)

    // Persist Hindi & Hinglish UI language
    prefs.uiLanguage = com.example.core.AppUiLanguage.HINDI
    assertEquals(com.example.core.AppUiLanguage.HINDI, com.example.core.AppPrefs(context).uiLanguage)
    assertEquals("इमेज स्टूडियो", com.example.core.appStringsFor(prefs.uiLanguage).imageStudioTitle)

    prefs.uiLanguage = com.example.core.AppUiLanguage.HINGLISH
    assertEquals(com.example.core.AppUiLanguage.HINGLISH, com.example.core.AppPrefs(context).uiLanguage)

    // Changing response language must NOT overwrite voice gender
    prefs.voiceGenderId = "male"
    prefs.language = AssistantLanguage.HINDI
    assertEquals("male", com.example.core.AppPrefs(context).voiceGenderId)
    prefs.language = AssistantLanguage.HINGLISH
    assertEquals("male", com.example.core.AppPrefs(context).voiceGenderId)
    prefs.language = AssistantLanguage.ENGLISH
    assertEquals("male", com.example.core.AppPrefs(context).voiceGenderId)

    // Reset back to English default
    prefs.uiLanguage = com.example.core.AppUiLanguage.ENGLISH
  }

  @Test
  fun `image model validator and error classifier return accurate error types`() {
    assertTrue(com.example.data.ai.isLikelyTextOnlyImageModel("gemini-2.5-flash"))
    assertTrue(com.example.data.ai.isLikelyTextOnlyImageModel("gpt-4o-mini"))
    assertFalse(com.example.data.ai.isLikelyTextOnlyImageModel("gemini-nano-banana-2.1"))
    assertFalse(com.example.data.ai.isLikelyTextOnlyImageModel("imagen-3.0-generate-002"))
    assertFalse(com.example.data.ai.isLikelyTextOnlyImageModel("gpt-image-1"))
    assertFalse(com.example.data.ai.isLikelyTextOnlyImageModel("dall-e-3"))

    assertEquals(
      com.example.data.ai.ImageStudioErrorType.INVALID_API_KEY,
      com.example.data.ai.classifyImageError("Invalid API key provided", httpCode = 401)
    )
    assertEquals(
      com.example.data.ai.ImageStudioErrorType.UNSUPPORTED_MODEL,
      com.example.data.ai.classifyImageError("Model not found", httpCode = 404)
    )
    assertEquals(
      com.example.data.ai.ImageStudioErrorType.INSUFFICIENT_QUOTA,
      com.example.data.ai.classifyImageError("Billing / quota exceeded", httpCode = 429)
    )
    assertEquals(
      com.example.data.ai.ImageStudioErrorType.NETWORK_ERROR,
      com.example.data.ai.classifyImageError("UnknownHostException: unable to resolve host")
    )
    assertEquals(
      com.example.data.ai.ImageStudioErrorType.EDIT_FAILED,
      com.example.data.ai.classifyImageError("Could not process source bitmap", isEdit = true)
    )
  }

  @Test
  fun `voice gender classifier uses strict tokens and never misclassifies english male as female`() {
    // Regression check: "english" contains substring "eng" which previously matched female!
    assertEquals("male", com.example.data.voice.classifyVoiceGender("english-male", "en-US"))
    assertEquals("female", com.example.data.voice.classifyVoiceGender("english-female", "en-US"))

    // Verified Google TTS voice tokens
    assertEquals("male", com.example.data.voice.classifyVoiceGender("en-us-x-iom-local", "en-US"))
    assertEquals("female", com.example.data.voice.classifyVoiceGender("en-us-x-sfg-local", "en-US"))
    assertEquals("male", com.example.data.voice.classifyVoiceGender("en-in-x-end-local", "en-IN"))
    assertEquals("female", com.example.data.voice.classifyVoiceGender("en-in-x-ena-local", "en-IN"))
    assertEquals("male", com.example.data.voice.classifyVoiceGender("hi-in-x-hid-local", "hi-IN"))
    assertEquals("female", com.example.data.voice.classifyVoiceGender("hi-in-x-hia-local", "hi-IN"))
    assertEquals("female", com.example.data.voice.classifyVoiceGender("hi-IN-Neural2-A", "hi-IN"))
    assertEquals("male", com.example.data.voice.classifyVoiceGender("hi-IN-Neural2-B", "hi-IN"))
    assertEquals("unknown", com.example.data.voice.classifyVoiceGender("generic-voice-xyz", "en-US"))
  }

  @Test
  fun `six slot voice mapping enforces strict gender lock and persists across restarts`() {
    val enMale = com.example.data.voice.VoiceDescriptor("en-in-x-end-local", "en-IN", "en", "IN")
    val enFemale = com.example.data.voice.VoiceDescriptor("en-in-x-ena-local", "en-IN", "en", "IN")
    val hiMale = com.example.data.voice.VoiceDescriptor("hi-in-x-hid-local", "hi-IN", "hi", "IN")
    val hiFemale = com.example.data.voice.VoiceDescriptor("hi-in-x-hia-local", "hi-IN", "hi", "IN")

    val fullPool = listOf(enMale, enFemale, hiMale, hiFemale)
    val maleResolved = com.example.data.voice.resolveVoicesByGender(
      pool = fullPool,
      preferredGender = com.example.data.voice.VoiceGender.MALE
    )
    assertEquals(enMale.name, maleResolved.activeEnglish?.name)
    assertEquals(hiMale.name, maleResolved.activeHindi?.name)
    assertEquals(hiMale.name, maleResolved.activeHinglish?.name)
    assertTrue(maleResolved.unavailableNotice.isBlank())

    val femaleResolved = com.example.data.voice.resolveVoicesByGender(
      pool = fullPool,
      preferredGender = com.example.data.voice.VoiceGender.FEMALE
    )
    assertEquals(enFemale.name, femaleResolved.activeEnglish?.name)
    assertEquals(hiFemale.name, femaleResolved.activeHindi?.name)
    assertEquals(hiFemale.name, femaleResolved.activeHinglish?.name)
    assertTrue(femaleResolved.unavailableNotice.isBlank())

    // Missing Hindi Male voice MUST return null instead of silently switching to Hindi Female!
    val noHindiMalePool = listOf(enMale, enFemale, hiFemale)
    val strictMale = com.example.data.voice.resolveVoicesByGender(
      pool = noHindiMalePool,
      preferredGender = com.example.data.voice.VoiceGender.MALE
    )
    assertEquals(enMale.name, strictMale.activeEnglish?.name)
    assertNull("Must NOT silently substitute female Hindi voice when Male is locked", strictMale.activeHindi)
    assertTrue(strictMale.unavailableNotice.contains("No Male Hindi voice"))

    // 6-slot overrides persist synchronously in AppPrefs
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = com.example.core.AppPrefs(context)
    prefs.setVoiceForSlot(com.example.data.voice.VoiceSlot.ENGLISH_MALE.key, "en-us-x-iom-local")
    prefs.setVoiceForSlot(com.example.data.voice.VoiceSlot.ENGLISH_FEMALE.key, "en-us-x-sfg-local")
    prefs.setVoiceForSlot(com.example.data.voice.VoiceSlot.HINDI_MALE.key, "hi-in-x-hid-local")
    prefs.setVoiceForSlot(com.example.data.voice.VoiceSlot.HINDI_FEMALE.key, "hi-in-x-hia-local")
    prefs.setVoiceForSlot(com.example.data.voice.VoiceSlot.HINGLISH_MALE.key, "hi-in-x-hib-local")
    prefs.setVoiceForSlot(com.example.data.voice.VoiceSlot.HINGLISH_FEMALE.key, "hi-in-x-hic-local")

    val reloaded = com.example.core.AppPrefs(context).getAllVoiceSlotMappings()
    assertEquals("en-us-x-iom-local", reloaded["en_male"])
    assertEquals("en-us-x-sfg-local", reloaded["en_female"])
    assertEquals("hi-in-x-hid-local", reloaded["hi_male"])
    assertEquals("hi-in-x-hia-local", reloaded["hi_female"])
    assertEquals("hi-in-x-hib-local", reloaded["hinglish_male"])
    assertEquals("hi-in-x-hic-local", reloaded["hinglish_female"])
  }

  @Test
  fun `camera session state persists synchronously and clears cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = com.example.core.AppPrefs(context)
    prefs.clearImageStudioSession()

    assertEquals("", prefs.pendingCameraPath)
    assertFalse(prefs.pendingCameraActive)
    assertEquals("", prefs.capturedPreviewPath)
    assertEquals("", prefs.imageEditSourcePath)
    assertEquals(0, prefs.imageStudioTab)

    prefs.pendingCameraPath = "/cache/camera_captures/cam_1.jpg"
    prefs.pendingCameraActive = true
    prefs.imageStudioTab = 1
    prefs.imageStudioPrompt = "Improve lighting"

    val reloaded = com.example.core.AppPrefs(context)
    assertEquals("/cache/camera_captures/cam_1.jpg", reloaded.pendingCameraPath)
    assertTrue(reloaded.pendingCameraActive)
    assertEquals(1, reloaded.imageStudioTab)
    assertEquals("Improve lighting", reloaded.imageStudioPrompt)

    // Clearing pending camera must keep edit source intact
    reloaded.imageEditSourcePath = "/files/attachments/cam_edit_1.jpg"
    reloaded.imageEditSourceLabel = "Camera photo"
    reloaded.clearPendingCameraSession()
    assertEquals("", reloaded.pendingCameraPath)
    assertFalse(reloaded.pendingCameraActive)
    assertEquals("/files/attachments/cam_edit_1.jpg", reloaded.imageEditSourcePath)

    reloaded.clearImageStudioSession()
    assertEquals("", reloaded.imageEditSourcePath)
    assertEquals("", reloaded.capturedPreviewPath)
    assertEquals(0, reloaded.imageStudioTab)
  }

  @Test
  fun `file attachment helper validates safely protects attachments and persists camera photos`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val helper = com.example.data.files.FileAttachmentHelper

      assertFalse(helper.isValidNonEmptyImageFile(null))
      assertFalse(helper.isValidNonEmptyImageFile(""))
      assertFalse(helper.isValidNonEmptyImageFile("/does/not/exist.jpg"))

      val tempFile = helper.createCameraCaptureFile(context)
      tempFile.writeBytes(ByteArray(0))
      assertFalse(helper.isValidNonEmptyImageFile(tempFile.absolutePath))

      // Write a real JPEG into temp capture dir
      val bmp = android.graphics.Bitmap.createBitmap(400, 300, android.graphics.Bitmap.Config.ARGB_8888)
      try {
        bmp.eraseColor(android.graphics.Color.BLUE)
        java.io.FileOutputStream(tempFile).use { out ->
          bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
        }
        assertTrue(helper.isValidNonEmptyImageFile(tempFile.absolutePath))

        // Downscaling decode must honor maxDim
        val scaled = helper.loadBitmapFromPath(tempFile.absolutePath, maxDim = 160)
        assertTrue(scaled != null && maxOf(scaled.width, scaled.height) <= 160)
        scaled?.recycle()

        // Persist accepted camera photo into filesDir/attachments
        val persisted = helper.persistCameraPhotoForEditing(context, tempFile.absolutePath, maxDim = 320).getOrThrow()
        assertTrue(persisted.exists())
        assertTrue(persisted.length() > 0L)
        assertTrue(persisted.parentFile?.name == "attachments")

        // safeDeleteTempFile MUST delete cacheDir/camera_captures file, NEVER filesDir/attachments file!
        helper.safeDeleteTempFile(context, persisted.absolutePath)
        assertTrue("Accepted attachment photo must never be deleted by safeDeleteTempFile", persisted.exists())

        helper.safeDeleteTempFile(context, tempFile.absolutePath)
        assertFalse("Temp camera capture file should be cleaned up", tempFile.exists())

        persisted.delete()
      } finally {
        if (!bmp.isRecycled) bmp.recycle()
      }
    }
  }

  @Test
  fun `zero quota detection flags free tier limit 0 accurately and marks error non retryable`() {
    assertTrue(com.example.data.ai.isZeroQuotaError("Quota exceeded for metric: generate_content_free_tier_requests, limit: 0, model: gemini-nano-banana-2.1"))
    assertTrue(com.example.data.ai.isZeroQuotaError("Free Tier quota limit of 0"))
    assertTrue(com.example.data.ai.isZeroQuotaError("RESOURCE_EXHAUSTED: please enable billing on Blaze plan"))
    assertFalse(com.example.data.ai.isZeroQuotaError("Connection timed out after 60 seconds"))
    assertFalse(com.example.data.ai.isZeroQuotaError("Invalid API key provided (HTTP 401)"))

    val zeroQuotaState = com.example.ui.ImageStudioUiState.Error(
      errorType = com.example.data.ai.ImageStudioErrorType.INSUFFICIENT_QUOTA,
      message = "Free Tier quota limit of 0",
      isZeroQuota = true
    )
    assertFalse(zeroQuotaState.isRetryable)

    val networkState = com.example.ui.ImageStudioUiState.Error(
      errorType = com.example.data.ai.ImageStudioErrorType.NETWORK_ERROR,
      message = "Timed out"
    )
    assertTrue(networkState.isRetryable)

    val authState = com.example.ui.ImageStudioUiState.Error(
      errorType = com.example.data.ai.ImageStudioErrorType.INVALID_API_KEY,
      message = "Bad key"
    )
    assertFalse(authState.isRetryable)

    val exc = com.example.data.ai.ImageStudioException(
      errorType = com.example.data.ai.ImageStudioErrorType.INSUFFICIENT_QUOTA,
      message = "limit: 0",
      isZeroQuota = true
    )
    assertTrue(exc.isZeroQuota)
    assertFalse(exc.isRetryable)
  }
}
