package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AiPersonalityEngine
import com.example.core.AssistantLanguage
import com.example.core.AssistantMode
import com.example.core.AssistantTone
import com.example.core.AyIdentityHelper
import com.example.core.MathFormatter
import com.example.core.OfflineCalculator
import com.example.core.PersonalityStyle
import com.example.core.ResponseLength
import com.example.core.UserMood
import com.example.data.local.AyDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.voice.SpeechLang
import com.example.data.voice.VoiceLanguageSegmenter
import com.example.ui.components.ContentSegment
import com.example.ui.components.parseMarkdownSegments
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
    assertEquals(
      "I was created by Aman Yadav.",
      AyIdentityHelper.matchDirectIdentityReply("Who created you?", AssistantLanguage.AUTO)
    )
    assertEquals(
      "My developer is Aman Yadav.",
      AyIdentityHelper.matchDirectIdentityReply("Who is your developer?", AssistantLanguage.AUTO)
    )
    assertEquals(
      "AY AI Assistant was developed by Aman Yadav.",
      AyIdentityHelper.matchDirectIdentityReply("Who developed AY AI Assistant?", AssistantLanguage.AUTO)
    )

    // Hindi (Devanagari)
    assertEquals(
      "मेरा नाम AY AI Assistant है।",
      AyIdentityHelper.matchDirectIdentityReply("तुम्हारा नाम क्या है?", AssistantLanguage.AUTO)
    )
    val hindiCreator = AyIdentityHelper.matchDirectIdentityReply("तुम्हें किसने बनाया?", AssistantLanguage.AUTO)
    assertTrue("Hindi creator should mention Aman Yadav", hindiCreator?.contains("Aman Yadav") == true)
    assertEquals(
      "मेरे डेवलपर Aman Yadav हैं।",
      AyIdentityHelper.matchDirectIdentityReply("तुम्हारा डेवलपर कौन है?", AssistantLanguage.AUTO)
    )
    assertEquals(
      "AY AI Assistant को Aman Yadav ने विकसित किया है।",
      AyIdentityHelper.matchDirectIdentityReply("AY AI Assistant को किसने विकसित किया?", AssistantLanguage.AUTO)
    )

    // Hinglish
    assertEquals(
      "Mera naam AY AI Assistant hai.",
      AyIdentityHelper.matchDirectIdentityReply("tumhara naam kya hai", AssistantLanguage.AUTO)
    )
    val hinglishCreator = AyIdentityHelper.matchDirectIdentityReply("tumhe kisne banaya", AssistantLanguage.AUTO)
    assertTrue("Hinglish creator should mention Aman Yadav", hinglishCreator?.contains("Aman Yadav") == true)
    assertEquals(
      "Mere developer Aman Yadav hain.",
      AyIdentityHelper.matchDirectIdentityReply("tumhara developer kaun hai", AssistantLanguage.AUTO)
    )
    assertEquals(
      "AY AI Assistant ko Aman Yadav ne develop kiya hai.",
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
      AssistantMode.SIMPLE to "Simple Mode"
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
}
