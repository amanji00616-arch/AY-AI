package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.AiPersonalityEngine
import com.example.core.AssistantLanguage
import com.example.core.AssistantMode
import com.example.core.AssistantTone
import com.example.core.AyIdentityHelper
import com.example.core.MathFormatter
import com.example.core.PersonalityStyle
import com.example.core.ResponseLength
import com.example.core.UserMood
import com.example.ui.components.ContentSegment
import com.example.ui.components.parseMarkdownSegments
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
    assertTrue(funPrompt.contains("Study Mode"))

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
}
