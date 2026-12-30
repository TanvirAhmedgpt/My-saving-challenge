package com.example.ai

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_RECAPTCHA_PLACEHOLDER = "recaptcha-site-key-pending-publish"

private fun isLikelyEmulatorOrTest(): Boolean {
  val fp = Build.FINGERPRINT.lowercase()
  val model = Build.MODEL.lowercase()
  val brand = Build.BRAND.lowercase()
  val device = Build.DEVICE.lowercase()
  val product = Build.PRODUCT.lowercase()
  val hardware = Build.HARDWARE.lowercase()
  return fp.contains("robolectric") ||
    fp.startsWith("generic") ||
    fp.startsWith("unknown") ||
    model.contains("google_sdk") ||
    model.contains("emulator") ||
    model.contains("android sdk built for") ||
    hardware.contains("goldfish") ||
    hardware.contains("ranchu") ||
    (brand.startsWith("generic") && device.startsWith("generic")) ||
    product.contains("sdk_gphone") ||
    product.contains("emulator") ||
    product.contains("simulator")
}

private fun resolveValidRecaptchaSiteKey(context: Context): String? {
  val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
  if (resId == 0) return null
  val siteKey = runCatching { context.getString(resId) }.getOrNull()?.trim().orEmpty()
  if (siteKey.isBlank() || siteKey == PENDING_RECAPTCHA_PLACEHOLDER) return null
  return siteKey
}

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    if (FirebaseApp.getApps(context).isEmpty()) {
      Log.w(TAG, "FirebaseApp not initialized; skipping App Check setup.")
      return
    }

    if (BuildConfig.DEBUG) {
      val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
      val persistenceKey = FirebaseApp.getInstance().persistenceKey
      val prefs =
        context.getSharedPreferences("$DEBUG_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)

      if (!debugToken.isNullOrEmpty()) {
        // CRITICAL: synchronous commit() so secret is persisted before provider initializes
        prefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
        Log.d(TAG, "App Check debug secret configured successfully.")
        FirebaseAppCheck.getInstance()
          .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        return
      }

      val hasSavedDebugSecret = !prefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()
      val siteKey = resolveValidRecaptchaSiteKey(context)

      // On real physical devices running sideloaded debug APKs without an injected debug token,
      // reCAPTCHA Enterprise attests the app automatically so AI Logic works without manual console setup.
      if (!isLikelyEmulatorOrTest() && !hasSavedDebugSecret && siteKey != null) {
        FirebaseAppCheck.getInstance()
          .installAppCheckProviderFactory(RecaptchaAppCheckProviderFactory.getInstance(siteKey))
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for physical device debug APK.")
      } else {
        Log.w(TAG, "No debug token found in Intent extra; using DebugAppCheckProviderFactory.")
        FirebaseAppCheck.getInstance()
          .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        Log.d(TAG, "DebugAppCheckProviderFactory installed.")
      }
    } else {
      val siteKey = resolveValidRecaptchaSiteKey(context)
      if (siteKey != null) {
        FirebaseAppCheck.getInstance()
          .installAppCheckProviderFactory(RecaptchaAppCheckProviderFactory.getInstance(siteKey))
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
      } else {
        Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
      }
    }
  } catch (e: Exception) {
    Log.e(TAG, "Failed to initialize Firebase App Check", e)
  }
}
