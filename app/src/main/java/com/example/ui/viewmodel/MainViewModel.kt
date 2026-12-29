package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.SavingsApp
import com.example.data.local.ChallengeEntity
import com.example.data.local.ChallengeNumberEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.WithdrawalEntity
import com.example.domain.AchievementBadge
import com.example.domain.AppLanguage
import com.example.domain.DailyChartPoint
import com.example.domain.MonthlyChartPoint
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.domain.UserSettings
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
  val isLoaded: Boolean = false,
  val settings: UserSettings = UserSettings(),
  val challenges: List<ChallengeEntity> = emptyList(),
  val activeChallenge: ChallengeEntity? = null,
  val allTransactions: List<TransactionEntity> = emptyList(),
  val activeTransactions: List<TransactionEntity> = emptyList(),
  val allWithdrawals: List<WithdrawalEntity> = emptyList(),
  val activeWithdrawals: List<WithdrawalEntity> = emptyList(),
  val totalWithdrawnActive: Int = 0,
  val active365CompletedNumbers: Map<Int, ChallengeNumberEntity> = emptyMap(),
  val totalSavedActive: Int = 0,
  val totalSavedAllChallenges: Int = 0,
  val remainingAmount: Int = 0,
  val progressPercent: Int = 0,
  val todayAvailable: Int = 0,
  val todaySaved: Int = 0,
  val completedDaysCount: Int = 0,
  val remainingDaysCount: Int = 0,
  val streakDays: Int = 0,
  val weeklyChart: List<DailyChartPoint> = emptyList(),
  val monthlyChart: List<MonthlyChartPoint> = emptyList(),
  val badges: List<AchievementBadge> = emptyList(),
  val motivationalMessage: String = "",
  val showInAppReminder: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = (application as SavingsApp).repository
  private val appContext = application.applicationContext

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val toastEvents = _toastEvents.asSharedFlow()

  private val _inAppReminderDismissedToday = MutableStateFlow(false)

  init {
    viewModelScope.launch {
      repository.ensureDefaultChallengeIfNeeded()
    }
  }

  val uiState: StateFlow<MainUiState> =
    combine(
      combine(
        repository.settingsFlow,
        repository.challengesFlow,
        repository.transactionsFlow,
      ) { settings, challenges, transactions -> Triple(settings, challenges, transactions) },
      combine(
        repository.challengeNumbersFlow,
        repository.withdrawalsFlow,
        _inAppReminderDismissedToday,
      ) { challengeNumbers, withdrawals, dismissedToday -> Triple(challengeNumbers, withdrawals, dismissedToday) },
    ) { first, second ->
        val settings = first.first
        val challenges = first.second
        val transactions = first.third
        val challengeNumbers = second.first
        val withdrawals = second.second
        val dismissedToday = second.third

        val activeChallenge =
          challenges.firstOrNull { it.id == settings.activeChallengeId } ?: challenges.firstOrNull()
        val activeId = activeChallenge?.id ?: 1L
        val activeTx = transactions.filter { it.challengeId == activeId }
        val activeWd = withdrawals.filter { it.challengeId == activeId }
        val totalWithdrawnActive = activeWd.sumOf { it.amount }
        val totalWithdrawnAll = withdrawals.sumOf { it.amount }
        val totalSavedActive = (activeTx.sumOf { it.amount } - totalWithdrawnActive).coerceAtLeast(0)
        val totalSavedAll = (transactions.sumOf { it.amount } - totalWithdrawnAll).coerceAtLeast(0)
        val target = activeChallenge?.targetAmount ?: SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
        val remaining = (target - totalSavedActive).coerceAtLeast(0)
        val progress =
          if (target > 0) ((totalSavedActive * 100f) / target).toInt().coerceIn(0, 100) else 0

        val todayKey = SmartSavingsEngine.todayDateKey()
        val todaySaved = activeTx.filter { it.dateKey == todayKey }.sumOf { it.amount }
        val todayAvailable =
          if (settings.todayAvailableDate == todayKey) settings.todayAvailableAmount else 0

        val completedNumbersMap =
          challengeNumbers.filter { it.challengeId == activeId }.associateBy { it.dayNumber }

        val method = activeChallenge?.let { SavingsMethod.fromId(it.methodId) }
        val completedDays =
          if (method == SavingsMethod.CHALLENGE_365) {
            completedNumbersMap.size
          } else {
            activeTx.map { it.dateKey }.distinct().size
          }
        val totalDays = activeChallenge?.targetDays ?: 365
        val remainingDays = (totalDays - completedDays).coerceAtLeast(0)
        val streak = SmartSavingsEngine.calculateStreak(transactions)

        val weekly = SmartSavingsEngine.buildWeeklyChart(transactions)
        val monthly = SmartSavingsEngine.buildMonthlyChart(transactions)
        val badges =
          SmartSavingsEngine.computeBadges(
            totalSavedAllTime = totalSavedAll,
            totalTransactions = transactions.size,
            streak = streak,
            completed365Numbers = challengeNumbers,
            challenges = challenges,
          )
        val motivation =
          SmartSavingsEngine.getMotivationalMessage(progress, streak, settings.language)

        val hasSysNotif = NotificationHelper.hasNotificationPermission(appContext)
        val showBanner =
          settings.onboardingCompleted &&
            !dismissedToday &&
            todaySaved == 0 &&
            (!hasSysNotif || !settings.notificationsEnabled)

        MainUiState(
          isLoaded = true,
          settings = settings,
          challenges = challenges,
          activeChallenge = activeChallenge,
          allTransactions = transactions,
          activeTransactions = activeTx,
          allWithdrawals = withdrawals,
          activeWithdrawals = activeWd,
          totalWithdrawnActive = totalWithdrawnActive,
          active365CompletedNumbers = completedNumbersMap,
          totalSavedActive = totalSavedActive,
          totalSavedAllChallenges = totalSavedAll,
          remainingAmount = remaining,
          progressPercent = progress,
          todayAvailable = todayAvailable,
          todaySaved = todaySaved,
          completedDaysCount = completedDays,
          remainingDaysCount = remainingDays,
          streakDays = streak,
          weeklyChart = weekly,
          monthlyChart = monthly,
          badges = badges,
          motivationalMessage = motivation,
          showInAppReminder = showBanner,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
      )

  fun dismissInAppReminder() {
    _inAppReminderDismissedToday.value = true
  }

  fun completeOnboarding(
    goalTitle: String,
    targetAmount: Int,
    targetDays: Int,
    reminderHour: Int,
    reminderMinute: Int,
    method: SavingsMethod,
  ) {
    viewModelScope.launch {
      repository.completeOnboarding(
        goalTitle = goalTitle,
        targetAmount = targetAmount,
        targetDays = targetDays,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        method = method,
      )
      NotificationHelper.scheduleDailyReminder(
        appContext,
        uiState.value.settings.notificationsEnabled,
        reminderHour,
        reminderMinute,
      )
    }
  }

  fun saveToday(
    availableToday: Int,
    saveAmount: Int,
    note: String,
    challengeDayNumber: Int? = null,
  ) {
    viewModelScope.launch {
      val active = uiState.value.activeChallenge ?: return@launch
      val method = SavingsMethod.fromId(active.methodId)
      val result =
        repository.logDailySavings(
          challengeId = active.id,
          amount = saveAmount,
          availableToday = availableToday,
          method = method,
          note = note,
          challengeDayNumber = challengeDayNumber,
        )
      val lang = uiState.value.settings.language
      result
        .onSuccess {
          val msg =
            if (saveAmount > 0) {
              if (lang == AppLanguage.BN) "৳$saveAmount সফলভাবে সেভ হয়েছে! দারুণ তানভীর!"
              else "৳$saveAmount saved successfully! Great job Tanvir!"
            } else {
              if (lang == AppLanguage.BN) "আজকের ব্যালেন্স ৳$availableToday আপডেট হয়েছে।"
              else "Today's balance ৳$availableToday updated."
            }
          _toastEvents.tryEmit(msg)
        }
        .onFailure {
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "সেভ করতে সমস্যা হয়েছে: ${it.message}"
            else "Could not save: ${it.message}"
          )
        }
    }
  }

  fun complete365Number(dayNumber: Int) {
    viewModelScope.launch {
      val active = uiState.value.activeChallenge ?: return@launch
      val result = repository.complete365DayNumber(active.id, dayNumber)
      val lang = uiState.value.settings.language
      result
        .onSuccess {
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "বক্স #$dayNumber (৳$dayNumber) সম্পন্ন হয়েছে! 🎉"
            else "Box #$dayNumber (৳$dayNumber) completed! 🎉"
          )
        }
        .onFailure {
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "বক্স #$dayNumber ইতিমধ্যে সম্পন্ন!"
            else "Box #$dayNumber is already completed!"
          )
        }
    }
  }

  fun updateTransaction(txId: Long, newAmount: Int, newNote: String) {
    viewModelScope.launch {
      repository.updateTransaction(txId, newAmount, newNote)
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "লেনদেন আপডেট হয়েছে" else "Transaction updated"
      )
    }
  }

  fun deleteTransaction(txId: Long) {
    viewModelScope.launch {
      repository.deleteTransaction(txId)
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "লেনদেন ডিলিট হয়েছে" else "Transaction deleted"
      )
    }
  }

  fun setTodayAvailableAmount(amount: Int) {
    viewModelScope.launch {
      repository.setTodayAvailableAmount(amount.coerceAtLeast(0))
    }
  }

  fun confirmSavingsWithdrawal(
    amount: Int,
    reason: String,
    classificationId: String,
    aiRecommendation: String,
    confirmationStatus: String,
  ) {
    viewModelScope.launch {
      val active = uiState.value.activeChallenge ?: return@launch
      val lang = uiState.value.settings.language
      repository
        .recordConfirmedWithdrawal(
          challengeId = active.id,
          amount = amount,
          reason = reason,
          classificationId = classificationId,
          aiRecommendation = aiRecommendation,
          userConfirmationStatus = confirmationStatus,
        )
        .onSuccess {
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "✅ ৳$amount সঞ্চয় উত্তোলন নিশ্চিত ও রেকর্ড করা হয়েছে।"
            else "✅ ৳$amount withdrawal confirmed and recorded."
          )
        }
        .onFailure {
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "উত্তোলন সম্ভব হয়নি: ${it.message}"
            else "Withdrawal failed: ${it.message}"
          )
        }
    }
  }

  fun deleteWithdrawal(withdrawalId: Long) {
    viewModelScope.launch {
      repository.deleteWithdrawal(withdrawalId)
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "উত্তোলনের রেকর্ড মুছে ফেলা হয়েছে" else "Withdrawal deleted"
      )
    }
  }

  fun updateProactiveCompanionSettings(
    morningEnabled: Boolean,
    morningHour: Int,
    morningMinute: Int,
    gentleFollowUpEnabled: Boolean,
    weeklyReviewEnabled: Boolean,
    monthlyReviewEnabled: Boolean,
  ) {
    viewModelScope.launch {
      repository.setProactiveCompanionSettings(
        morningEnabled,
        morningHour,
        morningMinute,
        gentleFollowUpEnabled,
        weeklyReviewEnabled,
        monthlyReviewEnabled,
      )
      NotificationHelper.scheduleMorningCheckIn(appContext, morningEnabled, morningHour, morningMinute)
      NotificationHelper.scheduleWeeklyAndMonthlyReviews(
        appContext,
        weeklyReviewEnabled,
        monthlyReviewEnabled,
      )
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "✅ AI কম্প্যানিয়ন সময়সূচি সেভ হয়েছে"
        else "✅ AI companion schedule saved"
      )
    }
  }

  fun toggleLanguage() {
    viewModelScope.launch {
      val next =
        if (uiState.value.settings.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
      repository.setLanguage(next)
    }
  }

  fun toggleTheme() {
    viewModelScope.launch {
      repository.setDarkTheme(!uiState.value.settings.isDarkTheme)
    }
  }

  fun updateNotificationSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    message: String,
  ) {
    viewModelScope.launch {
      repository.setNotificationSettings(enabled, hour, minute, message)
      NotificationHelper.scheduleDailyReminder(appContext, enabled, hour, minute)
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "রিমাইন্ডার সেটিংস সেভ হয়েছে" else "Reminder settings saved"
      )
    }
  }

  fun sendTestNotification() {
    val s = uiState.value.settings
    val sent =
      NotificationHelper.showDailyReminderNotification(
        context = appContext,
        title = "My Savings Challenge — তানভীর আহমেদ",
        message = s.customReminderMessage,
        bypassDuplicateCheck = true,
      )
    val lang = s.language
    _toastEvents.tryEmit(
      if (sent) {
        if (lang == AppLanguage.BN) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে!" else "Test notification sent!"
      } else {
        if (lang == AppLanguage.BN) "নোটিফিকেশন পারমিশন দেওয়া নেই!"
        else "Notification permission is not granted!"
      }
    )
  }

  fun addChallenge(title: String, method: SavingsMethod, targetAmount: Int, targetDays: Int) {
    viewModelScope.launch {
      repository.addChallenge(title, method, targetAmount, targetDays)
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "নতুন চ্যালেঞ্জ তৈরি হয়েছে!" else "New challenge created!"
      )
    }
  }

  fun switchChallenge(challengeId: Long) {
    viewModelScope.launch { repository.setActiveChallenge(challengeId) }
  }

  fun togglePauseChallenge(challengeId: Long) {
    viewModelScope.launch { repository.togglePauseChallenge(challengeId) }
  }

  fun resetActiveChallenge() {
    viewModelScope.launch {
      val active = uiState.value.activeChallenge ?: return@launch
      repository.resetChallenge(active.id)
      val lang = uiState.value.settings.language
      _toastEvents.tryEmit(
        if (lang == AppLanguage.BN) "চ্যালেঞ্জ রিসেট হয়েছে" else "Challenge reset"
      )
    }
  }

  suspend fun exportCsv(): String = repository.exportCsvHistory()

  suspend fun exportBackupJson(): String = repository.exportBackupJson()

  fun restoreBackupJson(jsonText: String) {
    viewModelScope.launch {
      val lang = uiState.value.settings.language
      repository
        .restoreBackupJson(jsonText)
        .onSuccess { count ->
          val s = uiState.value.settings
          NotificationHelper.scheduleDailyReminder(
            appContext,
            s.notificationsEnabled,
            s.reminderHour,
            s.reminderMinute,
          )
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "ব্যাকআপ রিস্টোর সফল! ($count টি লেনদেন)"
            else "Backup restored! ($count transactions)"
          )
        }
        .onFailure {
          _toastEvents.tryEmit(
            if (lang == AppLanguage.BN) "ভুল ব্যাকআপ ফাইল: ${it.message}"
            else "Invalid backup file: ${it.message}"
          )
        }
    }
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(application) as T
    }
  }
}
