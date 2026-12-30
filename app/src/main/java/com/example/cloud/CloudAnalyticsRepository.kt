package com.example.cloud

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

class CloudAnalyticsRepository(context: Context) {
  private val appContext = context.applicationContext
  private val firebaseReady: Boolean
    get() = FirebaseApp.getApps(appContext).isNotEmpty()

  private val db: FirebaseFirestore? by lazy {
    if (!firebaseReady) null
    else runCatching {
      FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }.getOrNull()
  }

  private val auth: FirebaseAuth? by lazy {
    if (!firebaseReady) null else runCatching { Firebase.auth }.getOrNull()
  }

  private val prefs = appContext.getSharedPreferences("cloud_profile_prefs", Context.MODE_PRIVATE)

  private fun requireUserId(): String {
    return auth?.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun isCurrentUserVerifiedDeveloper(): Boolean {
    val user = auth?.currentUser ?: return false
    return user.email.equals(DeveloperConstants.DEVELOPER_ADMIN_EMAIL, ignoreCase = true) &&
      user.isEmailVerified
  }

  fun getSavedLocationLabel(): String = prefs.getString("location_label", "").orEmpty()

  fun saveLocalLocationLabel(label: String) {
    prefs.edit().putString("location_label", label.trim().take(100)).apply()
  }

  fun getSavedAvatarBase64(): String = prefs.getString("avatar_base64", "").orEmpty()

  fun saveLocalAvatarBase64(b64: String) {
    prefs.edit().putString("avatar_base64", b64).apply()
  }

  fun observeOwnProfile(): Flow<UserAnalyticsDoc?> = flow {
    val uid = auth?.currentUser?.uid
    val firestore = db
    if (uid.isNullOrBlank() || firestore == null) {
      emit(null)
      return@flow
    }
    val path = "userAnalytics/$uid"
    emitAll(
      firestore.collection("userAnalytics")
        .document(uid)
        .snapshots()
        .map { snap ->
          snap.toObject(UserAnalyticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth?.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  /**
   * Lists ALL users' analytics documents. Strictly gated by Firestore security rules
   * to the verified developer/admin account (mimibd01862414612@gmail.com).
   */
  fun observeAllUsersForAdmin(): Flow<List<UserAnalyticsDoc>> = flow {
    val uid = auth?.currentUser?.uid
    val firestore = db
    if (uid.isNullOrBlank() || firestore == null || !isCurrentUserVerifiedDeveloper()) {
      emit(emptyList())
      return@flow
    }
    val path = "userAnalytics"
    emitAll(
      firestore.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(UserAnalyticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.lastOpenAt?.seconds ?: 0L }
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth?.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun syncCurrentUserAnalytics(
    displayName: String,
    selectedMethod: String,
    challengeTitle: String,
    totalSaved: Int,
    todaySaved: Int = 0,
    totalWithdrawn: Int,
    targetAmount: Int,
    streakDays: Int,
    incrementOpenCount: Boolean,
  ): Result<Unit> {
    var docPath = "userAnalytics/unauthenticated"
    return try {
      val user = auth?.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
      val firestore = db ?: return Result.failure(IllegalStateException("Firebase not initialized"))
      val uid = requireUserId()
      val docRef = firestore.collection("userAnalytics").document(uid)
      docPath = docRef.path

      val cleanName =
        displayName
          .ifBlank { user.displayName.orEmpty() }
          .ifBlank { "Savings User" }
          .take(100)
      val manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }.take(60)
      val model = Build.MODEL.orEmpty().take(80)
      val deviceModel = "$manufacturer $model".trim().ifBlank { "Android Device" }.take(100)
      val androidVer = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})".take(40)
      val locLabel = getSavedLocationLabel().take(100)
      val localAvatar = getSavedAvatarBase64()
      val photoUrl = user.photoUrl?.toString().orEmpty().take(500)
      val safeSaved = totalSaved.coerceAtLeast(0).toLong()
      val safeTodaySaved = todaySaved.coerceAtLeast(0).toLong()
      val safeWithdrawn = totalWithdrawn.coerceAtLeast(0).toLong()
      val safeNet = (safeSaved - safeWithdrawn).coerceAtLeast(0L)
      val safeTarget = targetAmount.coerceAtLeast(0).toLong()
      val safeStreak = streakDays.coerceIn(0, 10000).toLong()
      val ipAddress = fetchPublicIpAddressCached().take(64)
      val localNotifSent = prefs.getLong("total_notifs_sent", 0L).coerceAtLeast(0L)
      val lastNotifTitle = prefs.getString("last_notif_title", "").orEmpty().take(120)
      val responseStatus =
        when {
          safeTodaySaved > 0 -> "responding"
          incrementOpenCount -> "active"
          else -> "needs_followup"
        }

      val existingSnap = docRef.get().await()
      if (!existingSnap.exists()) {
        val createPayload =
          buildMap<String, Any> {
            put("userId", uid)
            put("displayName", cleanName)
            if (photoUrl.isNotEmpty()) put("photoUrl", photoUrl)
            if (localAvatar.isNotEmpty() && localAvatar.length <= 150000) {
              put("photoBase64", localAvatar)
            }
            put("deviceModel", deviceModel)
            put("manufacturer", manufacturer)
            put("androidVersion", androidVer)
            if (locLabel.isNotEmpty()) put("locationLabel", locLabel)
            if (ipAddress.isNotEmpty()) put("lastIpAddress", ipAddress)
            put("selectedMethod", selectedMethod.ifBlank { "challenge_365" }.take(40))
            if (challengeTitle.isNotBlank()) put("challengeTitle", challengeTitle.take(120))
            put("totalSaved", safeSaved)
            put("todaySaved", safeTodaySaved)
            put("totalWithdrawn", safeWithdrawn)
            put("netSaved", safeNet)
            put("targetAmount", safeTarget)
            put("streakDays", safeStreak)
            put("openCount", 1L)
            put("notificationsSentCount", localNotifSent)
            if (lastNotifTitle.isNotEmpty()) put("lastNotificationTitle", lastNotifTitle)
            put("responseCount", if (safeTodaySaved > 0) 1L else 0L)
            put("responseStatus", responseStatus)
            if (safeTodaySaved > 0) put("lastResponseAt", FieldValue.serverTimestamp())
            put("appVersion", DeveloperConstants.APP_VERSION)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
            put("lastOpenAt", FieldValue.serverTimestamp())
          }
        docRef.set(createPayload).await()
      } else {
        val remoteNotifSent = existingSnap.getLong("notificationsSentCount") ?: 0L
        val mergedNotifSent = maxOf(remoteNotifSent, localNotifSent)
        val updatePayload =
          buildMap<String, Any> {
            put("displayName", cleanName)
            if (photoUrl.isNotEmpty()) put("photoUrl", photoUrl)
            if (localAvatar.isNotEmpty() && localAvatar.length <= 150000) {
              put("photoBase64", localAvatar)
            }
            put("deviceModel", deviceModel)
            put("manufacturer", manufacturer)
            put("androidVersion", androidVer)
            if (locLabel.isNotEmpty()) put("locationLabel", locLabel)
            if (ipAddress.isNotEmpty()) put("lastIpAddress", ipAddress)
            put("selectedMethod", selectedMethod.ifBlank { "challenge_365" }.take(40))
            if (challengeTitle.isNotBlank()) put("challengeTitle", challengeTitle.take(120))
            put("totalSaved", safeSaved)
            put("todaySaved", safeTodaySaved)
            put("totalWithdrawn", safeWithdrawn)
            put("netSaved", safeNet)
            put("targetAmount", safeTarget)
            put("streakDays", safeStreak)
            put("notificationsSentCount", mergedNotifSent)
            if (lastNotifTitle.isNotEmpty()) put("lastNotificationTitle", lastNotifTitle)
            put("responseStatus", responseStatus)
            if (incrementOpenCount) {
              put("openCount", FieldValue.increment(1L))
              put("lastOpenAt", FieldValue.serverTimestamp())
              put("lastResponseAt", FieldValue.serverTimestamp())
            }
            put("appVersion", DeveloperConstants.APP_VERSION)
            put("updatedAt", FieldValue.serverTimestamp())
          }
        docRef.update(updatePayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveAvatarFromUri(uri: Uri): Result<String> {
    return try {
      val b64 = encodeAvatarFromUri(appContext, uri)
        ?: return Result.failure(IllegalArgumentException("Could not decode image"))
      saveLocalAvatarBase64(b64)
      val uid = auth?.currentUser?.uid
      val firestore = db
      if (!uid.isNullOrBlank() && firestore != null) {
        val docRef = firestore.collection("userAnalytics").document(uid)
        val snap = docRef.get().await()
        if (snap.exists()) {
          docRef.update(
            mapOf(
              "photoBase64" to b64,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      Result.success(b64)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "userAnalytics/${auth?.currentUser?.uid}")
      Result.failure(e)
    }
  }

  suspend fun updateLocationLabel(label: String): Result<Unit> {
    val clean = label.trim().take(100)
    saveLocalLocationLabel(clean)
    return try {
      val uid = auth?.currentUser?.uid ?: return Result.success(Unit)
      val firestore = db ?: return Result.success(Unit)
      val docRef = firestore.collection("userAnalytics").document(uid)
      val snap = docRef.get().await()
      if (snap.exists()) {
        docRef.update(
          mapOf(
            "locationLabel" to clean,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "userAnalytics/${auth?.currentUser?.uid}")
      Result.failure(e)
    }
  }

  fun getLastSeenCongratsId(): String = prefs.getString("last_seen_congrats_id", "").orEmpty()

  fun markCongratsSeen(id: String) {
    prefs.edit().putString("last_seen_congrats_id", id).apply()
  }

  fun getLastSeenCustomNotifyId(): String = prefs.getString("last_seen_custom_notify_id", "").orEmpty()

  fun markCustomNotifySeen(id: String) {
    prefs.edit().putString("last_seen_custom_notify_id", id).apply()
  }

  suspend fun recordUserResponse(status: String = "responding"): Result<Unit> {
    val uid = auth?.currentUser?.uid ?: return Result.success(Unit)
    val firestore = db ?: return Result.success(Unit)
    return try {
      val docRef = firestore.collection("userAnalytics").document(uid)
      val snap = docRef.get().await()
      if (snap.exists()) {
        docRef.update(
          mapOf(
            "lastResponseAt" to FieldValue.serverTimestamp(),
            "responseCount" to FieldValue.increment(1L),
            "responseStatus" to status.take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "userAnalytics/$uid")
      Result.failure(e)
    }
  }

  fun observeBroadcast(): Flow<BroadcastDoc?> = flow {
    val firestore = db
    if (auth?.currentUser == null || firestore == null) {
      emit(null)
      return@flow
    }
    val path = "appBroadcast/latest"
    emitAll(
      firestore.collection("appBroadcast")
        .document("latest")
        .snapshots()
        .map { snap ->
          snap.toObject(BroadcastDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth?.currentUser != null) {
            handleFirestoreError(toLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun publishBroadcast(message: String): Result<Unit> {
    val clean = message.trim().take(500)
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("বার্তা খালি রাখা যাবে না।"))
    if (!isCurrentUserVerifiedDeveloper()) {
      return Result.failure(SecurityException("শুধুমাত্র যাচাইকৃত ডেভেলপার ব্রডকাস্ট পাঠাতে পারবেন।"))
    }
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase not initialized"))
    val docPath = "appBroadcast/latest"
    return try {
      firestore.collection("appBroadcast")
        .document("latest")
        .set(
          mapOf(
            "message" to clean,
            "authorName" to DeveloperConstants.DEVELOPER_NAME_BN,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          SetOptions.merge(),
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun getSavedGitHubRepo(): String {
    val saved = prefs.getString("github_repo_slug", "").orEmpty().trim()
    return saved.ifBlank { normalizeGitHubRepoSlug(BuildConfig.DEFAULT_GITHUB_REPO) }
  }

  fun saveLocalGitHubRepo(repoInput: String) {
    val slug = normalizeGitHubRepoSlug(repoInput)
    if (slug.isNotBlank()) {
      prefs.edit().putString("github_repo_slug", slug).apply()
    }
  }

  fun getDismissedUpdateKey(): String = prefs.getString("dismissed_update_key", "").orEmpty()

  fun markUpdateDismissed(key: String) {
    prefs.edit().putString("dismissed_update_key", key).apply()
  }

  suspend fun publishAppUpdate(
    versionCode: Int,
    versionName: String,
    downloadUrl: String,
    releaseNotes: String,
    githubRepo: String,
  ): Result<Unit> {
    if (!isCurrentUserVerifiedDeveloper()) {
      return Result.failure(SecurityException("শুধুমাত্র যাচাইকৃত ডেভেলপার আপডেট প্রকাশ করতে পারবেন।"))
    }
    val cleanVersionName = versionName.trim().ifBlank { "${BuildConfig.VERSION_NAME}+" }.take(30)
    val cleanSlug = normalizeGitHubRepoSlug(githubRepo).take(200)
    if (cleanSlug.isNotBlank()) saveLocalGitHubRepo(cleanSlug)

    val rawUrl = downloadUrl.trim().take(500)
    val resolvedUrl =
      when {
        rawUrl.startsWith("https://") -> rawUrl
        rawUrl.isBlank() && cleanSlug.isNotBlank() ->
          "https://github.com/$cleanSlug/releases/latest"
        else ->
          return Result.failure(
            IllegalArgumentException("সঠিক https:// ডাউনলোড লিংক বা GitHub Repo দিন।")
          )
      }

    val cleanNotes =
      releaseNotes.trim().ifBlank { "নতুন ফিচার, AI উন্নতি এবং বাগ ফিক্স যুক্ত হয়েছে।" }.take(500)
    val safeCode = versionCode.coerceIn(1, 1_000_000).toLong()
    val broadcastMsg =
      "🚀 নতুন আপডেট v$cleanVersionName এসেছে! $cleanNotes\nডাউনলোড: $resolvedUrl".take(500)

    val firestore = db ?: return Result.failure(IllegalStateException("Firebase not initialized"))
    val docPath = "appBroadcast/latest"
    return try {
      firestore.collection("appBroadcast")
        .document("latest")
        .set(
          mapOf(
            "message" to broadcastMsg,
            "authorName" to DeveloperConstants.DEVELOPER_NAME_BN,
            "latestVersionCode" to safeCode,
            "latestVersionName" to cleanVersionName,
            "updateDownloadUrl" to resolvedUrl,
            "updateNotes" to cleanNotes,
            "githubRepo" to cleanSlug,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          SetOptions.merge(),
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendUpdateNotificationToAllUsers(
    users: List<UserAnalyticsDoc>,
    versionName: String,
    downloadUrl: String,
    releaseNotes: String,
  ): Result<Int> {
    if (!isCurrentUserVerifiedDeveloper()) {
      return Result.failure(SecurityException("শুধুমাত্র যাচাইকৃত ডেভেলপার নোটিফিকেশন পাঠাতে পারবেন।"))
    }
    var sent = 0
    val title = "🚀 নতুন আপডেট এসেছে (v$versionName)"
    val cleanNotes = releaseNotes.trim().take(180)
    val msg =
      "প্রিয় বন্ধু, My Savings Challenge-এর নতুন ভার্সন v$versionName রিলিজ হয়েছে! $cleanNotes\nডাউনলোড লিংক: $downloadUrl"
        .take(400)
    for (u in users) {
      val targetId = u.userId.ifBlank { u.id }
      if (targetId.isBlank() || targetId == auth?.currentUser?.uid) continue
      if (sendCustomDeveloperNotification(targetId, title, msg).isSuccess) {
        sent++
      }
    }
    return Result.success(sent)
  }

  fun evaluateBroadcastUpdate(doc: BroadcastDoc?): AppUpdateInfo? {
    if (doc == null) return null
    if (doc.githubRepo.isNotBlank()) {
      saveLocalGitHubRepo(doc.githubRepo)
    }
    val currentCode = BuildConfig.VERSION_CODE.toLong()
    val currentName = BuildConfig.VERSION_NAME
    val hasNewerCode = doc.latestVersionCode > currentCode
    val hasNewerName =
      doc.latestVersionName.isNotBlank() && isNewerVersionName(doc.latestVersionName, currentName)
    if (!hasNewerCode && !hasNewerName) return null

    val slug = normalizeGitHubRepoSlug(doc.githubRepo).ifBlank { getSavedGitHubRepo() }
    val url =
      doc.updateDownloadUrl.trim().takeIf { it.startsWith("https://") }
        ?: slug.takeIf { it.isNotBlank() }?.let { "https://github.com/$it/releases/latest" }
        ?: return null
    val verLabel =
      doc.latestVersionName.trim().ifBlank { "v${doc.latestVersionCode}" }
    return AppUpdateInfo(
      releaseKey = "cloud_${doc.latestVersionCode}_$verLabel",
      versionName = verLabel.removePrefix("v").removePrefix("V"),
      versionCode = doc.latestVersionCode,
      downloadUrl = url,
      releaseNotes = doc.updateNotes.ifBlank { doc.message },
      source = "cloud",
    )
  }

  suspend fun checkGitHubLatestRelease(repoInput: String = getSavedGitHubRepo()): AppUpdateInfo? =
    withContext(Dispatchers.IO) {
      val slug = normalizeGitHubRepoSlug(repoInput)
      if (slug.isBlank()) return@withContext null
      runCatching {
        val conn =
          (URL("https://api.github.com/repos/$slug/releases/latest").openConnection() as HttpURLConnection)
            .apply {
              connectTimeout = 6000
              readTimeout = 6000
              requestMethod = "GET"
              setRequestProperty("Accept", "application/vnd.github+json")
              setRequestProperty("User-Agent", "MySavingsChallenge-Android")
            }
        try {
          if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
          val raw = conn.inputStream.bufferedReader().use { it.readText() }
          val json = JSONObject(raw)
          val tagName = json.optString("tag_name", "").trim()
          if (tagName.isBlank()) return@runCatching null
          val cleanRemote = tagName.removePrefix("v").removePrefix("V").trim()
          if (!isNewerVersionName(cleanRemote, BuildConfig.VERSION_NAME)) {
            return@runCatching null
          }

          var downloadUrl = json.optString("html_url", "").trim()
          val assets = json.optJSONArray("assets")
          if (assets != null) {
            for (i in 0 until assets.length()) {
              val asset = assets.optJSONObject(i) ?: continue
              val name = asset.optString("name", "")
              val browserUrl = asset.optString("browser_download_url", "").trim()
              if (name.endsWith(".apk", ignoreCase = true) && browserUrl.startsWith("https://")) {
                downloadUrl = browserUrl
                break
              }
            }
          }
          if (!downloadUrl.startsWith("https://")) {
            downloadUrl = "https://github.com/$slug/releases/latest"
          }
          val body =
            json.optString("body", "").trim().ifBlank {
              "নতুন ভার্সন v$cleanRemote প্রস্তুত! আপডেট করতে নিচের বাটনে চাপুন।"
            }
          AppUpdateInfo(
            releaseKey = "gh_$tagName",
            versionName = cleanRemote,
            versionCode = 0L,
            downloadUrl = downloadUrl,
            releaseNotes = body.take(500),
            source = "github",
          )
        } finally {
          conn.disconnect()
        }
      }.getOrNull()
    }

  suspend fun sendDeveloperCongrats(targetUserId: String, message: String): Result<Unit> {
    val clean = message.trim().take(400)
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("অভিনন্দন বার্তা লিখুন।"))
    if (!isCurrentUserVerifiedDeveloper()) {
      return Result.failure(SecurityException("শুধুমাত্র যাচাইকৃত ডেভেলপার অভিনন্দন পাঠাতে পারবেন।"))
    }
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase not initialized"))
    val docPath = "userAnalytics/$targetUserId"
    val congratsId = "c_${System.currentTimeMillis()}"
    return try {
      firestore.collection("userAnalytics")
        .document(targetUserId)
        .update(
          mapOf(
            "developerCongratsId" to congratsId,
            "developerCongratsMessage" to clean,
            "developerCongratsAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendCustomDeveloperNotification(
    targetUserId: String,
    title: String,
    message: String,
  ): Result<Unit> {
    val cleanTitle = title.trim().ifBlank { "${DeveloperConstants.DEVELOPER_NAME_BN} • বার্তা" }.take(120)
    val cleanMsg = message.trim().take(400)
    if (cleanMsg.isEmpty()) return Result.failure(IllegalArgumentException("নোটিফিকেশন বার্তা লিখুন।"))
    if (!isCurrentUserVerifiedDeveloper()) {
      return Result.failure(SecurityException("শুধুমাত্র যাচাইকৃত ডেভেলপার নোটিফিকেশন পাঠাতে পারবেন।"))
    }
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase not initialized"))
    val docPath = "userAnalytics/$targetUserId"
    val notifyId = "n_${System.currentTimeMillis()}_${(100..999).random()}"
    return try {
      firestore.collection("userAnalytics")
        .document(targetUserId)
        .update(
          mapOf(
            "customNotifyId" to notifyId,
            "customNotifyTitle" to cleanTitle,
            "customNotifyMessage" to cleanMsg,
            "customNotifyAt" to FieldValue.serverTimestamp(),
            "notificationsSentCount" to FieldValue.increment(1L),
            "lastNotificationSentAt" to FieldValue.serverTimestamp(),
            "lastNotificationTitle" to cleanTitle,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendAutoAiFollowUpToInactiveUsers(users: List<UserAnalyticsDoc>): Result<Int> {
    if (!isCurrentUserVerifiedDeveloper()) {
      return Result.failure(SecurityException("শুধুমাত্র যাচাইকৃত ডেভেলপার অটো রিমাইন্ডার পাঠাতে পারবেন।"))
    }
    var sentCount = 0
    for (u in users) {
      val targetId = u.userId.ifBlank { u.id }
      if (targetId.isBlank() || targetId == auth?.currentUser?.uid) continue
      val firstName = u.displayName.substringBefore(" ").ifBlank { "বন্ধু" }
      val title = "🤖 ${DeveloperConstants.DEVELOPER_NAME_BN} • অটো AI রিমাইন্ডার"
      val msg =
        "আসসালামু আলাইকুম $firstName! আজকে এখনো আপনার সঞ্চয় দেখা যায়নি। কোনো চাপ নেই — সুযোগ পেলে আজ অল্প হলেও জমা করুন, আমি আপনার পাশেই আছি!"
      val res = sendCustomDeveloperNotification(targetId, title, msg)
      if (res.isSuccess) sentCount++
    }
    return Result.success(sentCount)
  }

  private suspend fun fetchPublicIpAddressCached(): String = withContext(Dispatchers.IO) {
    val cachedIp = prefs.getString("cached_public_ip", "").orEmpty()
    val cachedAt = prefs.getLong("cached_public_ip_at", 0L)
    if (cachedIp.isNotBlank() && System.currentTimeMillis() - cachedAt < 10 * 60_000L) {
      return@withContext cachedIp
    }
    val fetched =
      runCatching {
        val conn = (URL("https://api.ipify.org").openConnection() as HttpURLConnection).apply {
          connectTimeout = 4000
          readTimeout = 4000
          requestMethod = "GET"
        }
        try {
          if (conn.responseCode == HttpURLConnection.HTTP_OK) {
            conn.inputStream.bufferedReader().use { it.readText().trim().take(64) }
          } else ""
        } finally {
          conn.disconnect()
        }
      }.getOrDefault("")
    if (fetched.isNotBlank()) {
      prefs.edit()
        .putString("cached_public_ip", fetched)
        .putLong("cached_public_ip_at", System.currentTimeMillis())
        .apply()
      fetched
    } else {
      cachedIp
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun detectApproximateCity(): String? = withContext(Dispatchers.IO) {
    runCatching {
      val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
      val loc =
        lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
          ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
          ?: return@runCatching null
      val geocoder = Geocoder(appContext, Locale.ENGLISH)
      @Suppress("DEPRECATION")
      val list = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
      val addr = list?.firstOrNull() ?: return@runCatching null
      listOfNotNull(addr.locality ?: addr.subAdminArea ?: addr.adminArea, addr.countryName)
        .filter { it.isNotBlank() }
        .joinToString(", ")
        .ifBlank { null }
    }.getOrNull()
  }

  companion object {
    /**
     * Resizes selected gallery photo to a tiny 160x160 JPEG (<30KB base64)
     * so it fits comfortably inside Firestore rules without needing Cloud Storage.
     */
    suspend fun encodeAvatarFromUri(context: Context, uri: Uri): String? =
      withContext(Dispatchers.IO) {
        runCatching {
          val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return@runCatching null
          val maxDim = 160
          val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
          val w = (raw.width * ratio).toInt().coerceAtLeast(1)
          val h = (raw.height * ratio).toInt().coerceAtLeast(1)
          val scaled = Bitmap.createScaledBitmap(raw, w, h, true)
          val out = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
          val bytes = out.toByteArray()
          if (bytes.size > 100_000) return@runCatching null
          Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
      }

    fun decodeBase64Bitmap(b64: String): Bitmap? {
      if (b64.isBlank()) return null
      return runCatching {
        val bytes = Base64.decode(b64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
      }.getOrNull()
    }

    fun normalizeGitHubRepoSlug(input: String): String {
      val trimmed = input.trim()
      if (trimmed.isBlank()) return ""
      val cleaned =
        trimmed
          .removePrefix("https://github.com/")
          .removePrefix("http://github.com/")
          .removePrefix("github.com/")
          .removeSuffix(".git")
          .trim('/')
      val parts = cleaned.split('/').filter { it.isNotBlank() }
      return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else ""
    }

    fun isNewerVersionName(remote: String, current: String): Boolean {
      val remoteParts =
        remote.removePrefix("v").removePrefix("V").split('.', '-', '_')
          .mapNotNull { seg -> seg.filter { it.isDigit() }.toIntOrNull() }
      val currentParts =
        current.removePrefix("v").removePrefix("V").split('.', '-', '_')
          .mapNotNull { seg -> seg.filter { it.isDigit() }.toIntOrNull() }
      if (remoteParts.isEmpty()) return false
      val maxLen = maxOf(remoteParts.size, currentParts.size)
      for (i in 0 until maxLen) {
        val r = remoteParts.getOrElse(i) { 0 }
        val c = currentParts.getOrElse(i) { 0 }
        if (r > c) return true
        if (r < c) return false
      }
      return false
    }
  }
}
