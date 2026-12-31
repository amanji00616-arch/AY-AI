package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
var lastFirebaseInitError: String? = null
    private set

/**
 * Ensures the default [FirebaseApp] is initialized from the Firebase resources compiled
 * from `app/google-services.json`. Never crashes when those resources are absent; records
 * the exact diagnostic in [lastFirebaseInitError].
 */
fun ensureFirebaseInitialized(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            lastFirebaseInitError = null
            return true
        }

        // First attempt standard resource-based initialization
        val defaultInit = FirebaseApp.initializeApp(appContext)
        if (defaultInit != null) {
            lastFirebaseInitError = null
            return true
        }

        // Check resource presence explicitly to produce a precise diagnostic (and fallback builder if needed)
        val pkg = appContext.packageName
        val appId = readStringRes(appContext, "google_app_id", pkg)
        val apiKey = readStringRes(appContext, "google_api_key", pkg)
        val projectId = readStringRes(appContext, "project_id", pkg)
        val senderId = readStringRes(appContext, "gcm_defaultSenderId", pkg)
        val storageBucket = readStringRes(appContext, "google_storage_bucket", pkg)

        if (!appId.isNullOrBlank() && !apiKey.isNullOrBlank() && !projectId.isNullOrBlank()) {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
            if (!senderId.isNullOrBlank()) builder.setGcmSenderId(senderId)
            if (!storageBucket.isNullOrBlank()) builder.setStorageBucket(storageBucket)

            val built = FirebaseApp.initializeApp(appContext, builder.build())
            if (built != null) {
                lastFirebaseInitError = null
                Log.d(TAG, "FirebaseApp initialized via explicit FirebaseOptions from APK resources.")
                return true
            }
        }

        val missing = buildList {
            if (appId.isNullOrBlank()) add("google_app_id")
            if (apiKey.isNullOrBlank()) add("google_api_key")
            if (projectId.isNullOrBlank()) add("project_id")
        }
        lastFirebaseInitError = if (missing.isNotEmpty()) {
            "Missing Firebase resources in this APK (${missing.joinToString(", ")}). " +
                "Include app/google-services.json when building the APK (e.g. commit it to GitHub), " +
                "or switch to your own API key in API Management."
        } else {
            "FirebaseApp.initializeApp returned null for package $pkg."
        }
        Log.e(TAG, lastFirebaseInitError!!)
        false
    } catch (e: Exception) {
        lastFirebaseInitError = "Firebase initialization error: ${e.javaClass.simpleName}: ${e.localizedMessage.orEmpty()}"
        Log.e(TAG, lastFirebaseInitError!!, e)
        false
    }
}

private fun readStringRes(context: Context, name: String, packageName: String): String? {
    val id = context.resources.getIdentifier(name, "string", packageName)
    if (id == 0) return null
    return try {
        context.getString(id).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        // 1. Ensure FirebaseApp is initialized before touching FirebaseApp.getInstance() or App Check
        if (!ensureFirebaseInitialized(context)) {
            Log.w(TAG, "Skipping Firebase App Check setup: ${lastFirebaseInitError.orEmpty()}")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit is required so DebugAppCheckProviderFactory reads the secret immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
