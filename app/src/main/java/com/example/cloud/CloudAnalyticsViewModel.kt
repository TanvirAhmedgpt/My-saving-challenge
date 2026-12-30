package com.example.cloud

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.SavingsMethod
import com.example.notifications.NotificationHelper
import com.example.ui.viewmodel.MainUiState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface CloudUsersUiState {
  data object Idle : CloudUsersUiState
  data object Loading : CloudUsersUiState
  data class Success(val users: List<UserAnalyticsDoc>) : CloudUsersUiState
  data class Error(val message: String) : CloudUsersUiState
}

data class CloudProfileUiState(
  val currentUser: FirebaseUser? = null,
  val isVerifiedDeveloper: Boolean = false,
  val ownProfile: UserAnalyticsDoc? = null,
  val localAvatarBase64: String = "",
  val localLocationLabel: String = "",
  val isSyncing: Boolean = false,
  val lastSyncError: String? = null,
  val broadcast: BroadcastDoc? = null,
) {
  val effectiveDisplayName: String
    get() =
      currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: ownProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: if (isVerifiedDeveloper) DeveloperConstants.DEVELOPER_NAME_BN else "সঞ্চয় বন্ধু"

  val effectivePhotoBase64: String
    get() = localAvatarBase64.ifBlank { ownProfile?.photoBase64.orEmpty() }

  val effectivePhotoUrl: String
    get() = currentUser?.photoUrl?.toString().orEmpty().ifBlank { ownProfile?.photoUrl.orEmpty() }
}

class CloudAnalyticsViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = CloudAnalyticsRepository(application.applicationContext)
  private val appContext = application.applicationContext
  private val auth: FirebaseAuth? by lazy {
    if (FirebaseApp.getApps(appContext).isNotEmpty()) runCatching { Firebase.auth }.getOrNull() else null
  }

  private val _profileState =
    MutableStateFlow(
      CloudProfileUiState(
        currentUser = auth?.currentUser,
        isVerifiedDeveloper = repository.isCurrentUserVerifiedDeveloper(),
        localAvatarBase64 = repository.getSavedAvatarBase64(),
        localLocationLabel = repository.getSavedLocationLabel(),
      )
    )
  val profileState: StateFlow<CloudProfileUiState> = _profileState.asStateFlow()

  private val _allUsersState = MutableStateFlow<CloudUsersUiState>(CloudUsersUiState.Idle)
  val allUsersState: StateFlow<CloudUsersUiState> = _allUsersState.asStateFlow()

  private val _liveCongratsEvent = MutableStateFlow<DeveloperCongratsEvent?>(null)
  val liveCongratsEvent: StateFlow<DeveloperCongratsEvent?> = _liveCongratsEvent.asStateFlow()

  private val _customNotifyEvent = MutableStateFlow<CustomDeveloperNotificationEvent?>(null)
  val customNotifyEvent: StateFlow<CustomDeveloperNotificationEvent?> = _customNotifyEvent.asStateFlow()

  private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
  val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

  private val _isCheckingUpdate = MutableStateFlow(false)
  val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 6)
  val events = _events.asSharedFlow()

  private var ownProfileJob: Job? = null
  private var adminUsersJob: Job? = null
  private var broadcastJob: Job? = null
  private var openIncrementedThisSession = false

  init {
    startListenersForCurrentAuth()
    checkForUpdates(manual = false)
  }

  fun refreshAuthState() {
    val user = auth?.currentUser
    val isDev = repository.isCurrentUserVerifiedDeveloper()
    _profileState.value =
      _profileState.value.copy(
        currentUser = user,
        isVerifiedDeveloper = isDev,
        localAvatarBase64 = repository.getSavedAvatarBase64(),
        localLocationLabel = repository.getSavedLocationLabel(),
      )
    if (user == null) {
      openIncrementedThisSession = false
    }
    startListenersForCurrentAuth()
  }

  private fun startListenersForCurrentAuth() {
    ownProfileJob?.cancel()
    adminUsersJob?.cancel()
    broadcastJob?.cancel()

    val user = auth?.currentUser
    if (user == null) {
      _profileState.value = _profileState.value.copy(ownProfile = null, broadcast = null)
      _allUsersState.value = CloudUsersUiState.Idle
      return
    }

    ownProfileJob =
      viewModelScope.launch {
        repository
          .observeOwnProfile()
          .catch { err ->
            val fsErr =
              generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w("CloudAnalyticsVM", "Own profile stream error: ${err.message}")
          }
          .collect { doc ->
            _profileState.value = _profileState.value.copy(ownProfile = doc)
            // Show real-time live congratulation pushed by verified developer (for non-dev users)
            if (
              doc != null &&
                !repository.isCurrentUserVerifiedDeveloper() &&
                doc.developerCongratsId.isNotBlank() &&
                doc.developerCongratsMessage.isNotBlank() &&
                doc.developerCongratsId != repository.getLastSeenCongratsId()
            ) {
              _liveCongratsEvent.value =
                DeveloperCongratsEvent(
                  id = doc.developerCongratsId,
                  titleBn = "🎉 ডেভেলপারের পক্ষ থেকে অভিনন্দন!",
                  messageBn = doc.developerCongratsMessage,
                  milestoneTag = "লাইভ বার্তা",
                  isLiveFromDeveloper = true,
                )
              NotificationHelper.showDeveloperCongratsNotification(
                context = appContext,
                title = "🎉 ${DeveloperConstants.DEVELOPER_NAME_BN} আপনাকে অভিনন্দন জানিয়েছেন!",
                body = doc.developerCongratsMessage,
              )
            }
            // Show real-time custom notification pushed by verified developer (for non-dev users)
            if (
              doc != null &&
                !repository.isCurrentUserVerifiedDeveloper() &&
                doc.customNotifyId.isNotBlank() &&
                doc.customNotifyMessage.isNotBlank() &&
                doc.customNotifyId != repository.getLastSeenCustomNotifyId()
            ) {
              val nTitle =
                doc.customNotifyTitle.ifBlank { "${DeveloperConstants.DEVELOPER_NAME_BN} • বার্তা" }
              _customNotifyEvent.value =
                CustomDeveloperNotificationEvent(
                  id = doc.customNotifyId,
                  title = nTitle,
                  message = doc.customNotifyMessage,
                )
              NotificationHelper.showDeveloperCustomNotification(
                context = appContext,
                title = nTitle,
                body = doc.customNotifyMessage,
              )
            }
          }
      }

    broadcastJob =
      viewModelScope.launch {
        repository
          .observeBroadcast()
          .catch { err ->
            val fsErr =
              generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w("CloudAnalyticsVM", "Broadcast stream error: ${err.message}")
          }
          .collect { b ->
            _profileState.value = _profileState.value.copy(broadcast = b)
            if (b != null) {
              val cloudUpdate = repository.evaluateBroadcastUpdate(b)
              if (cloudUpdate != null && cloudUpdate.releaseKey != repository.getDismissedUpdateKey()) {
                _availableUpdate.value = cloudUpdate
              } else if (b.githubRepo.isNotBlank()) {
                checkForUpdates(manual = false)
              }
            }
          }
      }

    if (repository.isCurrentUserVerifiedDeveloper()) {
      _allUsersState.value = CloudUsersUiState.Loading
      adminUsersJob =
        viewModelScope.launch {
          repository
            .observeAllUsersForAdmin()
            .catch { err ->
              val fsErr =
                generateSequence(err) { it.cause }
                  .filterIsInstance<FirebaseFirestoreException>()
                  .firstOrNull()
              if (fsErr == null && err is CancellationException) throw err
              _allUsersState.value =
                CloudUsersUiState.Error(
                  err.localizedMessage ?: "ব্যবহারকারীর তালিকা লোড করা যায়নি।"
                )
            }
            .collect { users ->
              _allUsersState.value = CloudUsersUiState.Success(users)
            }
        }
    } else {
      _allUsersState.value = CloudUsersUiState.Idle
    }
  }

  fun syncNow(mainUiState: MainUiState, forceIncrementOpen: Boolean = false) {
    val user = auth?.currentUser ?: return
    if (!mainUiState.isLoaded) return
    val shouldIncrement = forceIncrementOpen || !openIncrementedThisSession
    if (shouldIncrement) openIncrementedThisSession = true

    val active = mainUiState.activeChallenge
    val methodId = active?.methodId ?: SavingsMethod.CHALLENGE_365.id
    val totalDeposited = mainUiState.activeTransactions.sumOf { it.amount }
    val targetAmt = active?.targetAmount ?: 0
    val displayName =
      user.displayName?.takeIf { it.isNotBlank() }
        ?: if (repository.isCurrentUserVerifiedDeveloper()) DeveloperConstants.DEVELOPER_NAME_BN
        else mainUiState.settings.userName.ifBlank { "Savings User" }

    viewModelScope.launch {
      _profileState.value = _profileState.value.copy(isSyncing = true, lastSyncError = null)
      val res =
        repository.syncCurrentUserAnalytics(
          displayName = displayName,
          selectedMethod = methodId,
          challengeTitle = active?.title.orEmpty(),
          totalSaved = totalDeposited,
          todaySaved = mainUiState.todaySaved,
          totalWithdrawn = mainUiState.totalWithdrawnActive,
          targetAmount = targetAmt,
          streakDays = mainUiState.streakDays,
          incrementOpenCount = shouldIncrement,
        )
      res.onFailure { e ->
        _profileState.value = _profileState.value.copy(lastSyncError = e.localizedMessage)
      }
      _profileState.value = _profileState.value.copy(isSyncing = false)
    }
  }

  fun uploadAvatar(uri: Uri) {
    viewModelScope.launch {
      _profileState.value = _profileState.value.copy(isSyncing = true)
      val res = repository.saveAvatarFromUri(uri)
      res
        .onSuccess { b64 ->
          _profileState.value = _profileState.value.copy(localAvatarBase64 = b64, isSyncing = false)
          _events.tryEmit("✅ প্রোফাইল ছবি সফলভাবে আপডেট হয়েছে!")
        }
        .onFailure {
          _profileState.value = _profileState.value.copy(isSyncing = false)
          _events.tryEmit("ছবি আপডেট করা যায়নি। অনুগ্রহ করে অন্য ছবি চেষ্টা করুন।")
        }
    }
  }

  fun setLocationLabel(label: String) {
    viewModelScope.launch {
      val clean = label.trim().take(100)
      repository.updateLocationLabel(clean)
      _profileState.value = _profileState.value.copy(localLocationLabel = clean)
      _events.tryEmit("📍 অবস্থান সেট হয়েছে: $clean")
    }
  }

  fun detectLocationWithConsent() {
    viewModelScope.launch {
      val city = repository.detectApproximateCity()
      if (!city.isNullOrBlank()) {
        repository.updateLocationLabel(city)
        _profileState.value = _profileState.value.copy(localLocationLabel = city)
        _events.tryEmit("📍 অবস্থান শনাক্ত হয়েছে: $city")
      } else {
        _events.tryEmit("স্বয়ংক্রিয় অবস্থান পাওয়া যায়নি। তালিকা থেকে আপনার জেলা বেছে নিন।")
      }
    }
  }

  fun sendDeveloperCongrats(targetUserId: String, targetUserName: String, message: String) {
    viewModelScope.launch {
      val res = repository.sendDeveloperCongrats(targetUserId, message)
      res
        .onSuccess { _events.tryEmit("🎉 $targetUserName-কে লাইভ অভিনন্দন পাঠানো হয়েছে!") }
        .onFailure { e -> _events.tryEmit("পাঠানো যায়নি: ${e.localizedMessage}") }
    }
  }

  fun sendCustomNotification(
    targetUserId: String,
    targetUserName: String,
    title: String,
    message: String,
  ) {
    viewModelScope.launch {
      val res = repository.sendCustomDeveloperNotification(targetUserId, title, message)
      res
        .onSuccess { _events.tryEmit("🔔 $targetUserName-কে কাস্টম নোটিফিকেশন পাঠানো হয়েছে!") }
        .onFailure { e -> _events.tryEmit("পাঠানো যায়নি: ${e.localizedMessage}") }
    }
  }

  fun sendAutoAiRemindersToInactiveUsers(users: List<UserAnalyticsDoc>) {
    val inactive = users.filter { it.todaySaved == 0L && it.userId != auth?.currentUser?.uid }
    if (inactive.isEmpty()) {
      _events.tryEmit("সব ব্যবহারকারীই আজ সঞ্চয় করেছেন! কোনো ফলো-আপ দরকার নেই।")
      return
    }
    viewModelScope.launch {
      val res = repository.sendAutoAiFollowUpToInactiveUsers(inactive)
      res
        .onSuccess { count ->
          _events.tryEmit("🤖 $count জন অনিয়মিত ব্যবহারকারীকে অটো AI রিমাইন্ডার পাঠানো হয়েছে!")
        }
        .onFailure { e -> _events.tryEmit("পাঠানো যায়নি: ${e.localizedMessage}") }
    }
  }

  fun dismissCustomNotifyEvent(markResponded: Boolean = true) {
    val current = _customNotifyEvent.value
    if (current != null) {
      repository.markCustomNotifySeen(current.id)
      if (markResponded) {
        viewModelScope.launch { repository.recordUserResponse("responding") }
      }
    }
    _customNotifyEvent.value = null
  }

  fun recordUserEngagement() {
    if (auth?.currentUser == null) return
    viewModelScope.launch { repository.recordUserResponse("responding") }
  }

  fun publishBroadcast(message: String) {
    viewModelScope.launch {
      val res = repository.publishBroadcast(message)
      res
        .onSuccess { _events.tryEmit("📢 সব ব্যবহারকারীর জন্য বার্তা প্রকাশিত হয়েছে!") }
        .onFailure { e -> _events.tryEmit("প্রকাশ করা যায়নি: ${e.localizedMessage}") }
    }
  }

  fun getSavedGitHubRepo(): String = repository.getSavedGitHubRepo()

  fun checkForUpdates(manual: Boolean = true) {
    viewModelScope.launch {
      _isCheckingUpdate.value = true
      try {
        val currentBroadcast = _profileState.value.broadcast
        val cloudUpdate = repository.evaluateBroadcastUpdate(currentBroadcast)
        val repoSlug =
          CloudAnalyticsRepository.normalizeGitHubRepoSlug(
            currentBroadcast?.githubRepo.orEmpty()
          ).ifBlank { repository.getSavedGitHubRepo() }
        val ghUpdate =
          if (repoSlug.isNotBlank()) repository.checkGitHubLatestRelease(repoSlug) else null
        val chosen = ghUpdate ?: cloudUpdate
        if (chosen != null) {
          if (manual || chosen.releaseKey != repository.getDismissedUpdateKey()) {
            _availableUpdate.value = chosen
          }
        } else if (manual) {
          _events.tryEmit(
            "✅ আপনি সর্বশেষ ভার্সনেই আছেন (v${com.example.BuildConfig.VERSION_NAME})"
          )
        }
      } finally {
        _isCheckingUpdate.value = false
      }
    }
  }

  fun dismissAvailableUpdate(rememberChoice: Boolean = true) {
    val current = _availableUpdate.value
    if (current != null && rememberChoice) {
      repository.markUpdateDismissed(current.releaseKey)
    }
    _availableUpdate.value = null
  }

  fun publishAppUpdate(
    versionCode: Int,
    versionName: String,
    downloadUrl: String,
    releaseNotes: String,
    githubRepo: String,
    notifyAllExistingUsers: Boolean,
    allUsers: List<UserAnalyticsDoc>,
  ) {
    viewModelScope.launch {
      val res =
        repository.publishAppUpdate(
          versionCode = versionCode,
          versionName = versionName,
          downloadUrl = downloadUrl,
          releaseNotes = releaseNotes,
          githubRepo = githubRepo,
        )
      res
        .onSuccess {
          val resolvedLink =
            downloadUrl.trim().takeIf { it.startsWith("https://") }
              ?: CloudAnalyticsRepository.normalizeGitHubRepoSlug(githubRepo)
                .takeIf { it.isNotBlank() }
                ?.let { "https://github.com/$it/releases/latest" }
              ?: ""
          if (notifyAllExistingUsers && allUsers.isNotEmpty() && resolvedLink.isNotBlank()) {
            val sentCount =
              repository
                .sendUpdateNotificationToAllUsers(
                  users = allUsers,
                  versionName = versionName.ifBlank { "${com.example.BuildConfig.VERSION_NAME}+" },
                  downloadUrl = resolvedLink,
                  releaseNotes = releaseNotes,
                )
                .getOrDefault(0)
            _events.tryEmit(
              "🚀 আপডেট প্রকাশিত হয়েছে এবং $sentCount জন ব্যবহারকারীকে নোটিফিকেশন পাঠানো হয়েছে!"
            )
          } else {
            _events.tryEmit("🚀 নতুন ভার্সন আপডেট সফলভাবে প্রকাশিত হয়েছে!")
          }
        }
        .onFailure { e ->
          _events.tryEmit("আপডেট প্রকাশ করা যায়নি: ${e.localizedMessage}")
        }
    }
  }

  /**
   * Triggers an immediate live congratulation popup & notification from Mohammad Tanvir Ahmed
   * ONLY for regular (non-developer) users when they save money or reach a milestone.
   */
  fun triggerInstantDeveloperCongratsIfRegularUser(
    savedAmount: Int,
    newTotalSaved: Int,
    targetAmount: Int,
    boxDayNumber: Int? = null,
  ) {
    if (savedAmount <= 0 || repository.isCurrentUserVerifiedDeveloper()) return
    val name = _profileState.value.effectiveDisplayName.substringBefore(" ").ifBlank { "প্রিয় বন্ধু" }
    val prevTotal = (newTotalSaved - savedAmount).coerceAtLeast(0)
    val prevPct = if (targetAmount > 0) (prevTotal * 100) / targetAmount else 0
    val newPct = if (targetAmount > 0) ((newTotalSaved * 100) / targetAmount).coerceAtMost(100) else 0

    val milestoneTag =
      when {
        targetAmount > 0 && newTotalSaved >= targetAmount && prevTotal < targetAmount -> "🏆 লক্ষ্য ১০০% পূর্ণ!"
        prevPct < 75 && newPct >= 75 -> "🌟 ৭৫% মাইলফলক!"
        prevPct < 50 && newPct >= 50 -> "🔥 ৫০% মাইলফলক!"
        prevPct < 25 && newPct >= 25 -> "✨ ২৫% মাইলফলক!"
        prevTotal < 10_000 && newTotalSaved >= 10_000 -> "💎 ৳১০,০০০ মাইলফলক!"
        prevTotal < 5_000 && newTotalSaved >= 5_000 -> "🥇 ৳৫,০০০ মাইলফলক!"
        prevTotal < 1_000 && newTotalSaved >= 1_000 -> "🎉 ৳১,০০০ মাইলফলক!"
        prevTotal < 500 && newTotalSaved >= 500 -> "🌱 ৳৫০০ মাইলফলক!"
        boxDayNumber != null -> "📦 ৩৬৫ বক্স #$boxDayNumber সম্পন্ন!"
        else -> "✨ আজকের সঞ্চয় সম্পন্ন!"
      }

    val msg =
      when {
        targetAmount > 0 && newTotalSaved >= targetAmount ->
          "মাশাআল্লাহ $name! আমি ${DeveloperConstants.DEVELOPER_NAME_BN} আপনাকে আন্তরিক অভিনন্দন জানাচ্ছি! আপনি আপনার সম্পূর্ণ সঞ্চয়ের লক্ষ্য (৳$targetAmount) পূরণ করেছেন। আপনার এই শৃঙ্খলা সত্যিই অনুপ্রেরণাদায়ক! ❤️"
        boxDayNumber != null ->
          "অভিনন্দন $name! আপনি ৩৬৫ দিনের চ্যালেঞ্জের বক্স #$boxDayNumber (৳$savedAmount) সফলভাবে সম্পন্ন করেছেন। আপনার মোট সঞ্চয় এখন ৳$newTotalSaved — দারুণ এগিয়ে যাচ্ছেন! — ${DeveloperConstants.DEVELOPER_NAME_BN}"
        else ->
          "অভিনন্দন $name! আজকের ৳$savedAmount সঞ্চয় করার জন্য আপনাকে অনেক ধন্যবাদ। ছোট ছোট এই সঞ্চয়ই একদিন আপনার বড় স্বপ্ন পূরণ করবে। আপনার মোট সঞ্চয় এখন ৳$newTotalSaved! — ${DeveloperConstants.DEVELOPER_NAME_BN}"
      }

    _liveCongratsEvent.value =
      DeveloperCongratsEvent(
        id = "local_${System.currentTimeMillis()}",
        titleBn = "🎉 ডেভেলপারের পক্ষ থেকে অভিনন্দন!",
        messageBn = msg,
        amountSaved = savedAmount,
        milestoneTag = milestoneTag,
        isLiveFromDeveloper = false,
      )

    NotificationHelper.showDeveloperCongratsNotification(
      context = appContext,
      title = "🎉 $milestoneTag • ${DeveloperConstants.DEVELOPER_NAME_BN}",
      body = "$name, ৳$savedAmount সঞ্চয়ের জন্য অভিনন্দন! মোট সঞ্চয় এখন ৳$newTotalSaved।",
    )
  }

  fun dismissLiveCongrats() {
    val current = _liveCongratsEvent.value
    if (current != null && current.isLiveFromDeveloper) {
      repository.markCongratsSeen(current.id)
    }
    _liveCongratsEvent.value = null
  }

  fun signOut(credentialManager: CredentialManager) {
    signOutGoogle(
      credentialManager = credentialManager,
      scope = viewModelScope,
      onSignOutComplete = { refreshAuthState() },
    )
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return CloudAnalyticsViewModel(application) as T
    }
  }
}
