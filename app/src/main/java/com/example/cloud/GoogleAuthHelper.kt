package com.example.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

private fun resolveWebClientId(context: Context): String? {
  val resId =
    context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
  if (resId == 0) return null
  return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

@Suppress("DEPRECATION")
private fun getAppSigningSha1(context: Context): String? =
  runCatching {
    val pm = context.packageManager
    val sigBytes =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signers = info.signingInfo?.apkContentsSigners
        signers?.firstOrNull()?.toByteArray()
      } else {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
      } ?: return@runCatching null
    val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
    digest.joinToString(":") { "%02X".format(it) }
  }.getOrNull()

private suspend fun signInWithBrowserOAuthFallback(activity: Activity): Boolean {
  val pending = Firebase.auth.pendingAuthResult
  if (pending != null) {
    pending.await()
    return Firebase.auth.currentUser != null
  }
  val provider =
    OAuthProvider.newBuilder("google.com")
      .setScopes(listOf("email", "profile"))
      .build()
  Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
  return Firebase.auth.currentUser != null
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (FirebaseApp.getApps(context).isEmpty()) {
    onUnauthenticated()
    return
  }
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val activity = context.findActivity() ?: run {
    onUnauthenticated()
    return
  }
  scope.launch {
    try {
      val pending = Firebase.auth.pendingAuthResult
      if (pending != null) {
        pending.await()
        if (Firebase.auth.currentUser != null) {
          onAuthSuccess()
          return@launch
        }
      }
      val clientId =
        resolveWebClientId(context) ?: run {
          onUnauthenticated()
          return@launch
        }
      val googleIdOption =
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(clientId)
          .setAutoSelectEnabled(true)
          .build()
      val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val activity =
    context.findActivity() ?: run {
      onAuthError("Google Sign-In চালু করতে Activity context পাওয়া যায়নি।")
      return
    }
  if (FirebaseApp.getApps(context).isEmpty()) {
    onAuthError("Firebase কনফিগারেশন (google-services.json) এই বিল্ডে যুক্ত নেই।")
    return
  }
  val clientId =
    resolveWebClientId(context) ?: run {
      onAuthError("Google Sign-In কনফিগারেশন (default_web_client_id) পাওয়া যায়নি।")
      return
    }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  scope.launch {
    var primaryError: Exception? = null
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
        return@launch
      } else {
        primaryError = IllegalStateException("অপ্রত্যাশিত credential টাইপ: ${cred.type}")
      }
    } catch (e: GetCredentialCancellationException) {
      val msg = e.errorMessage?.toString().orEmpty() + " " + e.message.orEmpty()
      val isRealConfigOrBlockError =
        msg.contains("28444") ||
          msg.contains("Developer console", ignoreCase = true) ||
          msg.contains("blocked", ignoreCase = true) ||
          msg.contains("Cannot find", ignoreCase = true)
      if (!isRealConfigOrBlockError) {
        Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
        onAuthCancelled()
        return@launch
      }
      primaryError = e
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("Auth", "Primary Credential Manager Google Sign-In failed, trying Firebase OAuth fallback", e)
      primaryError = e
    }

    // Fallback: Firebase Auth browser OAuth flow when Play Services Credential Manager rejects SHA-1 or fails
    try {
      if (signInWithBrowserOAuthFallback(activity)) {
        onAuthSuccess()
        return@launch
      }
    } catch (e: CancellationException) {
      throw e
    } catch (fallbackErr: Exception) {
      Log.e("Auth", "OAuth fallback also failed", fallbackErr)
      val errText = primaryError?.localizedMessage ?: fallbackErr.localizedMessage ?: "সাইন-ইন করা যায়নি।"
      val sha1 = getAppSigningSha1(context)
      val shaHint =
        if (!sha1.isNullOrBlank() &&
          !sha1.equals("EF:93:CD:9D:6B:BA:C7:35:47:EA:3A:90:C2:34:EE:88:13:8D:CB:D3", ignoreCase = true)
        ) {
          "\n⚠️ APK SHA-1 মিলছে না ($sha1)। GitHub-এ debug.keystore.base64 ফাইলটি আপলোড করে APK বানান।"
        } else {
          ""
        }
      onAuthError("লগইন ব্যর্থ হয়েছে: $errText$shaHint")
      return@launch
    }

    onAuthError(primaryError?.localizedMessage ?: "সাইন-ইন সম্পন্ন করা যায়নি।")
  }
}

fun signOutGoogle(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        runCatching { Firebase.auth.signOut() }
        onSignOutComplete()
      }
    }
  }
}

@Composable
fun GoogleSignInButton(
  label: String = "Google দিয়ে সাইন-ইন করুন",
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }

  Button(
    onClick = {
      isLoading = true
      onGoogleSignInClicked(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {
          isLoading = false
          onAuthSuccess()
        },
        onAuthError = { msg ->
          isLoading = false
          onAuthError(msg)
        },
        scope = scope,
        onAuthCancelled = { isLoading = false },
      )
    },
    enabled = !isLoading,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("google_sign_in_btn"),
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(22.dp),
        color = MaterialTheme.colorScheme.onPrimary,
        strokeWidth = 2.dp,
      )
    } else {
      Icon(Icons.Rounded.AccountCircle, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(label, fontWeight = FontWeight.Bold)
    }
  }
}
