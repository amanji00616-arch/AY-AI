package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.AssistantLanguage
import com.example.core.AyIdentityHelper
import org.junit.Assert.assertEquals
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
}
