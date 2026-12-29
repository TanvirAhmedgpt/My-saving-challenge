package com.example.ai

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.SavingsApp
import com.example.data.local.AiMemoryEntity
import com.example.data.local.AiMessageEntity
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.DailyFinancialReport
import com.example.domain.MonthlyFinancialReport
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.ui.viewmodel.FinanceUiState
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AiFriendViewModel"

data class AiFriendCombinedState(
  val messages: List<AiMessageEntity> = emptyList(),
  val memories: List<AiMemoryEntity> = emptyList(),
  val personality: AiPersonality = AiPersonality.AUTO,
  val lastLowSavingsAskedDate: String = "",
)

private enum class LaunchTimeStatus {
  LATE_AFTER_REMINDER,
  EARLY_BEFORE_REMINDER,
  ON_TIME,
  ALREADY_SAVED,
}

fun MainUiState.toAiFinancialSnapshot(
  financeUiState: FinanceUiState? = null,
  isDeveloperAccount: Boolean = false,
  activeUserName: String = "",
): AiFinancialSnapshot {
  val active = activeChallenge
  val target = active?.targetAmount ?: SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
  val totalDays = active?.targetDays ?: 365
  val methodLabel =
    active?.let { AppStrings.methodLabel(SavingsMethod.fromId(it.methodId), AppLanguage.EN) }
      ?: "365 Days Challenge"
  val suggestion =
    SmartSavingsEngine.calculateSmartSuggestion(
      availableToday = todayAvailable,
      targetAmount = target,
      savedSoFar = totalSavedActive,
      totalTargetDays = totalDays,
      completedDaysCount = completedDaysCount,
    )
  val dateFmt = SimpleDateFormat("dd MMM", Locale.US)
  val recentSummary =
    if (allTransactions.isEmpty()) "None yet (0 actual transactions recorded)."
    else {
      allTransactions.take(5).joinToString("; ") { tx ->
        val notePart = if (tx.note.isNotBlank()) " (${tx.note})" else ""
        "${dateFmt.format(Date(tx.timestamp))}: ৳${tx.amount}$notePart"
      }
    }
  val weeklySum = weeklyChart.sumOf { it.amount }
  val monthSum = monthlyChart.lastOrNull()?.amount ?: 0
  val daysWithoutSave = weeklyChart.count { it.amount == 0 }
  val trendNote =
    when {
      allTransactions.isEmpty() -> "User has not logged any transaction yet."
      daysWithoutSave >= 5 -> "User missed saving on $daysWithoutSave of the last 7 days."
      daysWithoutSave >= 3 ->
        "Saving pace slowed slightly this week ($daysWithoutSave missed days in last 7 days)."
      else -> "User is saving consistently this week."
    }

  val mReport = financeUiState?.monthlyReport
  val topCats =
    mReport?.categoryBreakdown?.take(5)?.joinToString("; ") {
      "${it.label}: ৳${it.amount} (${"%.0f".format(it.percent)}%)"
    }?.ifBlank { "No expenses recorded this month." } ?: "No expenses recorded yet."

  val budgetAlerts =
    financeUiState?.budgetAlerts?.joinToString("; ") {
      "${it.label}: ৳${it.spentAmount}/৳${it.limitAmount} (${it.usagePercent}%)"
    }?.ifBlank { "All budgets on track." } ?: "No budgets configured yet."

  val resolvedName =
    activeUserName.takeIf { it.isNotBlank() }
      ?: if (isDeveloperAccount) settings.userName else "প্রিয় বন্ধু"

  return AiFinancialSnapshot(
    userName = resolvedName,
    challengeTitle = active?.title ?: "My Savings Challenge",
    methodLabel = methodLabel,
    targetAmount = target,
    actualSavedTotal = totalSavedActive,
    actualSavedAllChallenges = totalSavedAllChallenges,
    remainingTarget = remainingAmount,
    totalTargetDays = totalDays,
    completedDays = completedDaysCount,
    remainingDays = remainingDaysCount,
    todayAvailable = todayAvailable,
    todaySaved = todaySaved,
    suggestedTodayAmount = suggestion.suggestedAmount,
    streakDays = streakDays,
    completed365Boxes = active365CompletedNumbers.size,
    last7DaysTotal = weeklySum,
    thisMonthTotal = monthSum,
    recentTransactionsSummary = recentSummary,
    recentDifficultiesNote = trendNote,
    openingBalance = financeUiState?.openingBalance ?: settings.openingBalance,
    realAvailableBalance = financeUiState?.availableBalanceNow ?: 0,
    todayIncome = financeUiState?.todayIncome ?: 0,
    todayExpense = financeUiState?.todayExpense ?: 0,
    monthIncome = mReport?.totalIncome ?: 0,
    monthExpense = mReport?.totalExpense ?: 0,
    monthSavings = mReport?.totalSavings ?: monthSum,
    prevMonthExpense = mReport?.prevMonthExpense ?: 0,
    monthExpenseChangePct = mReport?.expenseChangePercentVsPrev,
    topExpenseCategoriesSummary = topCats,
    budgetAlertsSummary = budgetAlerts,
    frequentSmallExpensesNote = mReport?.frequentSmallExpensesNote ?: "",
    isDeveloperAccount = isDeveloperAccount,
  )
}

class AiFriendViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = (application as SavingsApp).repository
  private val aiService = AiSavingsFriendService()

  private val _chatUiState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
  val chatUiState: StateFlow<AiChatUiState> = _chatUiState.asStateFlow()

  private val _liveGreetingText = MutableStateFlow(AiSavingsFriendService.DEFAULT_GREETING_BN)
  val liveGreetingText: StateFlow<String> = _liveGreetingText.asStateFlow()

  private val _isGreetingStreaming = MutableStateFlow(false)
  val isGreetingStreaming: StateFlow<Boolean> = _isGreetingStreaming.asStateFlow()

  private val _liveReaction = MutableStateFlow<AiLiveReaction?>(null)
  val liveReaction: StateFlow<AiLiveReaction?> = _liveReaction.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val events = _events.asSharedFlow()

  private var autoGreetingTriggeredThisSession = false

  val dataState: StateFlow<AiFriendCombinedState> =
    combine(
      repository.aiMessagesFlow,
      repository.aiMemoriesFlow,
      repository.settingsFlow,
    ) { msgs, mems, settings ->
      AiFriendCombinedState(
        messages = msgs,
        memories = mems,
        personality = AiPersonality.AUTO,
        lastLowSavingsAskedDate = settings.lastLowSavingsAskedDate,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AiFriendCombinedState(),
      )

  init {
    viewModelScope.launch {
      if (repository.getAiMessagesOnce().isEmpty()) {
        repository.addAiMessage(
          role = "model",
          text = AiSavingsFriendService.DEFAULT_GREETING_BN,
          contextTag = "daily_greeting",
        )
      }
    }
  }

  private fun evaluateLaunchTimeStatus(mainUiState: MainUiState): Pair<LaunchTimeStatus, String> {
    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val reminderMinutes = mainUiState.settings.reminderHour * 60 + mainUiState.settings.reminderMinute
    val status =
      when {
        mainUiState.todaySaved > 0 -> LaunchTimeStatus.ALREADY_SAVED
        nowMinutes > reminderMinutes -> LaunchTimeStatus.LATE_AFTER_REMINDER
        nowMinutes < reminderMinutes - 120 -> LaunchTimeStatus.EARLY_BEFORE_REMINDER
        else -> LaunchTimeStatus.ON_TIME
      }
    val note =
      when (status) {
        LaunchTimeStatus.LATE_AFTER_REMINDER ->
          "Current time is past today's reminder time and user hasn't saved yet today. Warmly ask 'স্যার, আজকের নির্ধারিত সময় তো পার হয়ে গেল, এখনো জমা দেননি কেন? সব ঠিক আছে তো? আজকে কত টাকা জমা করতে চান?'"
        LaunchTimeStatus.EARLY_BEFORE_REMINDER ->
          "Current time is much earlier than today's reminder time. Cheerfully notice: 'স্যার, আজকে খুব তাড়াতাড়ি জমা দেওয়ার জন্য চলে আসছেন! কী অবস্থা, ভালো আছেন? আজকে কত টাকা জমা করতে চান?'"
        LaunchTimeStatus.ON_TIME ->
          "Right around today's reminder time and user hasn't saved yet. Greet warmly: 'স্যার, কী অবস্থা, ভালো আছেন? আজকের সঞ্চয়ের সময় হয়ে গেছে — আজকে কত টাকা জমা করতে চান?'"
        LaunchTimeStatus.ALREADY_SAVED ->
          "User already saved ৳${mainUiState.todaySaved} today! Greet happily, appreciate today's effort, and ask if he'd like to save extra, log an expense, or check today's report."
      }
    return status to note
  }

  /**
   * Time-aware auto app-open check-in that compares current time vs configured reminder time
   * and shows an interactive live popup with 1-tap auto-save quick chips!
   */
  fun triggerAutoAppOpenGreeting(
    mainUiState: MainUiState,
    financeUiState: FinanceUiState? = null,
    isDeveloperAccount: Boolean = false,
    activeUserName: String = "",
  ) {
    if (autoGreetingTriggeredThisSession || !mainUiState.isLoaded) return
    autoGreetingTriggeredThisSession = true

    val isDevMentor = !isDeveloperAccount
    val (timeStatus, statusNote) = evaluateLaunchTimeStatus(mainUiState)
    val quickChips =
      listOf("৳20 জমা দাও", "৳50 জমা দাও", "৳100 জমা দাও", "৳200 জমা দাও", "আজকে পারব না")
    val popupTitle =
      if (isDevMentor) {
        com.example.cloud.DeveloperConstants.DEVELOPER_NAME_BN
      } else {
        when (timeStatus) {
          LaunchTimeStatus.LATE_AFTER_REMINDER -> "স্যার, এখনো জমা দেননি!"
          LaunchTimeStatus.EARLY_BEFORE_REMINDER -> "খুব তাড়াতাড়ি চলে আসছেন!"
          LaunchTimeStatus.ALREADY_SAVED -> "দারুণ আছেন স্যার!"
          LaunchTimeStatus.ON_TIME -> "স্যার, কী অবস্থা?"
        }
      }
    val badgeText =
      if (isDevMentor) "ডেভেলপার AI মেন্টর • Auto" else "Auto Check-in"

    _liveReaction.value =
      AiLiveReaction(
        titleBn = popupTitle,
        text = "",
        isLoading = true,
        badgeBn = badgeText,
        quickActionLabels = quickChips,
        isDeveloperMentorPersona = isDevMentor,
      )

    viewModelScope.launch {
      val personality = AiPersonality.fromId(mainUiState.settings.aiPersonalityId)
      val snapshot =
        mainUiState.toAiFinancialSnapshot(
          financeUiState = financeUiState,
          isDeveloperAccount = isDeveloperAccount,
          activeUserName = activeUserName,
        )
      val memories = repository.getAiMemoriesOnce()
      val history = repository.getAiMessagesOnce()
      val nowStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
      val remStr =
        com.example.domain.WithdrawalImpactCalculator.format12Hour(
          mainUiState.settings.reminderHour,
          mainUiState.settings.reminderMinute,
        )

      val prompt =
        if (isDevMentor) {
          "User (${snapshot.userName}) just opened My Savings Challenge at $nowStr (reminder: $remStr). " +
            "Speak warmly in first person as the app developer মোহাম্মদ তানভীর আহমেদ checking in on them in 2–3 concise Bengali sentences! " +
            "If todaySaved == 0, gently encourage them to save even a small amount today without pressure. " +
            "If todaySaved > 0, congratulate them warmly! Never invent numbers."
        } else {
          "The user (মোহাম্মদ তানভীর আহমেদ) just opened the app at $nowStr (configured daily reminder time: $remStr). " +
            "TIME STATUS: $statusNote " +
            "Speak naturally in 2–3 warm Bengali sentences like a caring real friend checking in. " +
            "Mention one tiny real detail naturally (streak, today's income/expense, or budget alert if any). " +
            "Never invent numbers, never pressure him."
        }

      _isGreetingStreaming.value = true
      try {
        val reply =
          aiService.streamChatReply(
            userMessage = prompt,
            historyMessages = history,
            personality = personality,
            snapshot = snapshot,
            memories = memories,
            onPartialText = { partial ->
              if (partial.isNotBlank()) {
                _liveGreetingText.value = partial
                _liveReaction.value =
                  AiLiveReaction(
                    titleBn = popupTitle,
                    text = partial,
                    isLoading = false,
                    isStreaming = true,
                    badgeBn = badgeText,
                    quickActionLabels = quickChips,
                    isDeveloperMentorPersona = isDevMentor,
                  )
              }
            },
          )

        if (reply.isNotBlank()) {
          _liveGreetingText.value = reply
          _liveReaction.value =
            AiLiveReaction(
              titleBn = popupTitle,
              text = reply,
              badgeBn = badgeText,
              quickActionLabels = quickChips,
              isDeveloperMentorPersona = isDevMentor,
            )
          val todayKey = SmartSavingsEngine.todayDateKey()
          val alreadyGreetedToday =
            history.any { it.dateKey == todayKey && it.contextTag == "auto_open_greeting" }
          if (!alreadyGreetedToday) {
            repository.addAiMessage(
              role = "model",
              text = reply,
              contextTag = "auto_open_greeting",
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Auto open greeting fallback used: ${e.message}")
        val fallback =
          if (isDevMentor) {
            if (snapshot.todaySaved > 0) {
              "আসসালামু আলাইকুম ${snapshot.userName}! আমি ${com.example.cloud.DeveloperConstants.DEVELOPER_NAME_BN}। আজ ইতিমধ্যে ৳${snapshot.todaySaved} সঞ্চয় করেছেন — দারুণ হচ্ছে, এগিয়ে যান!"
            } else {
              "আসসালামু আলাইকুম ${snapshot.userName}! আমি ${com.example.cloud.DeveloperConstants.DEVELOPER_NAME_BN} (ডেভেলপার)। কেমন আছেন? আজকে ছোট্ট একটা সঞ্চয় দিয়ে দিনটা শুরু করবেন নাকি?"
            }
          } else {
            when (timeStatus) {
              LaunchTimeStatus.LATE_AFTER_REMINDER ->
                "স্যার, কী অবস্থা ভালো আছেন? আজকের নির্ধারিত সময় তো পার হয়ে গেল, এখনো জমা দেননি কেন? সব ঠিক আছে তো? আজকে কত টাকা জমা করতে চান?"
              LaunchTimeStatus.EARLY_BEFORE_REMINDER ->
                "স্যার, আজকে খুব তাড়াতাড়ি জমা দেওয়ার জন্য চলে আসছেন! কী অবস্থা, ভালো আছেন? আজকে কত টাকা জমা করতে চান?"
              LaunchTimeStatus.ALREADY_SAVED ->
                "আসসালামু আলাইকুম স্যার! কেমন আছেন? আজ ইতিমধ্যে ৳${snapshot.todaySaved} জমা করেছেন — দারুণ হচ্ছে! চাইলে আরও জমাতে পারেন বা আজকের হিসাব দেখতে পারেন।"
              LaunchTimeStatus.ON_TIME ->
                "স্যার, কী অবস্থা ভালো আছেন? আজকের সঞ্চয়ের সময় হয়ে গেছে — আজকে কত টাকা জমা করতে চান?"
            }
          }
        _liveGreetingText.value = fallback
        _liveReaction.value =
          AiLiveReaction(
            titleBn = popupTitle,
            text = fallback,
            badgeBn = badgeText,
            quickActionLabels = quickChips,
            isDeveloperMentorPersona = isDevMentor,
          )
      } finally {
        _isGreetingStreaming.value = false
      }
    }
  }

  /**
   * Automatically reacts to every manual deposit, 365-box completion, or skip.
   */
  fun triggerAutoDepositReaction(
    availableToday: Int,
    savedAmount: Int,
    suggestedAmount: Int,
    note: String,
    boxDayNumber: Int? = null,
    mainUiState: MainUiState,
    financeUiState: FinanceUiState? = null,
    autoSavedSummaryBn: String? = null,
    isDeveloperAccount: Boolean = false,
    activeUserName: String = "",
  ) {
    val isDevMentor = !isDeveloperAccount
    val todayKey = SmartSavingsEngine.todayDateKey()
    val updatedSavedToday = mainUiState.todaySaved + savedAmount
    val updatedTotalActive = mainUiState.totalSavedActive + savedAmount
    val updatedTotalAll = mainUiState.totalSavedAllChallenges + savedAmount
    val updatedRemaining = (mainUiState.remainingAmount - savedAmount).coerceAtLeast(0)

    val titleBn =
      if (isDevMentor) {
        com.example.cloud.DeveloperConstants.DEVELOPER_NAME_BN
      } else {
        when {
          savedAmount == 0 -> "আমার সঞ্চয় বন্ধু শুনছে…"
          boxDayNumber != null -> "বক্স #$boxDayNumber নিয়ে বন্ধু বলছে!"
          suggestedAmount > 0 && savedAmount > suggestedAmount -> "দারুণ সেভিংস, স্যার!"
          suggestedAmount > 0 && savedAmount < suggestedAmount -> "একটু খোঁজ নিচ্ছি, স্যার…"
          else -> "আমার সঞ্চয় বন্ধু বলছে…"
        }
      }

    val badgeBn =
      when {
        isDevMentor -> "ডেভেলপার AI মেন্টর • Auto"
        savedAmount == 0 -> "Auto • যত্নশীল মোড"
        boxDayNumber != null || (suggestedAmount > 0 && savedAmount >= suggestedAmount) ->
          "Auto • মোটিভেশন মোড"
        suggestedAmount > 0 && savedAmount < suggestedAmount -> "Auto • ফ্রেন্ডলি মোড"
        else -> "Auto AI"
      }

    _liveReaction.value =
      AiLiveReaction(
        titleBn = titleBn,
        text = "",
        isLoading = true,
        badgeBn = badgeBn,
        autoSavedSummaryBn = autoSavedSummaryBn,
        isDeveloperMentorPersona = isDevMentor,
      )

    if (savedAmount == 0) {
      viewModelScope.launch {
        val reply = AiSavingsFriendService.SKIP_TODAY_REPLY_BN
        repository.addAiMessage(role = "model", text = reply, contextTag = "skip_today")
        _liveReaction.value =
          AiLiveReaction(
            titleBn = "কোনো সমস্যা নেই, স্যার!",
            text = reply,
            badgeBn = badgeBn,
            autoSavedSummaryBn = autoSavedSummaryBn,
          )
      }
      return
    }

    viewModelScope.launch {
      val personality = AiPersonality.fromId(mainUiState.settings.aiPersonalityId)
      val snapshot =
        mainUiState.toAiFinancialSnapshot(
          financeUiState = financeUiState,
          isDeveloperAccount = isDeveloperAccount,
          activeUserName = activeUserName,
        ).copy(
          todayAvailable = availableToday,
          todaySaved = updatedSavedToday,
          actualSavedTotal = updatedTotalActive,
          actualSavedAllChallenges = updatedTotalAll,
          remainingTarget = updatedRemaining,
          suggestedTodayAmount = suggestedAmount,
          completed365Boxes =
            if (boxDayNumber != null) mainUiState.active365CompletedNumbers.size + 1
            else mainUiState.active365CompletedNumbers.size,
        )
      val memories = repository.getAiMemoriesOnce()
      val history = repository.getAiMessagesOnce()

      val alreadyAskedLowToday = mainUiState.settings.lastLowSavingsAskedDate == todayKey
      val isLowSave = suggestedAmount > 0 && savedAmount < suggestedAmount && boxDayNumber == null

      if (isLowSave && !alreadyAskedLowToday) {
        repository.setLastLowSavingsAskedDate(todayKey)
      }

      val prompt =
        when {
          boxDayNumber != null ->
            "The user just completed 365-Day Challenge Box #$boxDayNumber (৳$savedAmount saved just now; actual total now ৳$updatedTotalActive, remaining ৳$updatedRemaining). " +
              "React immediately in 2–3 warm, joyful Bengali sentences calling him 'স্যার' once."
          isLowSave && !alreadyAskedLowToday ->
            "The user just saved ৳$savedAmount (note: '$note') while having ৳$availableToday available today; suggested amount was ৳$suggestedAmount. Actual total is now ৳$updatedTotalActive. " +
              "In 2–3 warm, caring Bengali sentences (call him 'স্যার' once), gently ask if everything is okay without pressure or shame."
          savedAmount >= suggestedAmount && suggestedAmount > 0 ->
            "The user just saved ৳$savedAmount right now (note: '$note'), meeting or beating the suggested ৳$suggestedAmount! Actual total is now ৳$updatedTotalActive. " +
              "Congratulate him warmly in 2–3 natural Bengali sentences calling him 'স্যার' once!"
          else ->
            "The user just saved ৳$savedAmount right now (note: '$note'). Actual total is now ৳$updatedTotalActive. " +
              "React warmly in 2–3 caring Bengali sentences calling him 'স্যার' once!"
        }

      _chatUiState.value = AiChatUiState.Loading
      try {
        val reply =
          aiService.streamChatReply(
            userMessage = prompt,
            historyMessages = history,
            personality = personality,
            snapshot = snapshot,
            memories = memories,
            onPartialText = { partial ->
              _chatUiState.value = AiChatUiState.Streaming(partial)
              _liveReaction.value =
                AiLiveReaction(
                  titleBn = titleBn,
                  text = partial,
                  isLoading = false,
                  isStreaming = true,
                  badgeBn = badgeBn,
                  autoSavedSummaryBn = autoSavedSummaryBn,
                  isDeveloperMentorPersona = isDevMentor,
                )
            },
          )

        if (reply.isNotBlank()) {
          _liveGreetingText.value = reply
          repository.addAiMessage(
            role = "model",
            text = reply,
            contextTag = if (isLowSave) "low_savings_check" else "deposit_reaction",
          )
          _chatUiState.value = AiChatUiState.Idle
          _liveReaction.value =
            AiLiveReaction(
              titleBn = titleBn,
              text = reply,
              badgeBn = badgeBn,
              autoSavedSummaryBn = autoSavedSummaryBn,
              isDeveloperMentorPersona = isDevMentor,
            )
        } else {
          _chatUiState.value = AiChatUiState.Idle
          _liveReaction.value = null
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Auto deposit AI reaction failed", e)
        val fallback =
          if (isDevMentor) {
            if (isLowSave) {
              "আমি ${com.example.cloud.DeveloperConstants.DEVELOPER_NAME_BN} বলছি — আজকে আপনি ৳$savedAmount জমা রাখলেন। কোনো সমস্যা থাকলে আমাকে বলুন, চাপ নেওয়ার কোনো দরকার নেই!"
            } else {
              "মাশাআল্লাহ ${snapshot.userName}! আমি ${com.example.cloud.DeveloperConstants.DEVELOPER_NAME_BN} আপনাকে অভিনন্দন জানাচ্ছি। এইমাত্র ৳$savedAmount জমা হলো, মোট সঞ্চয় এখন ৳$updatedTotalActive!"
            }
          } else {
            if (isLowSave) {
              "স্যার, আজকে আপনি ৳$savedAmount জমা রাখলেন। সব ঠিক আছে তো? কোনো জরুরি খরচ থাকলে বলুন — জোর করে বেশি জমানোর দরকার নেই।"
            } else {
              "মাশাআল্লাহ স্যার! এইমাত্র ৳$savedAmount সফলভাবে জমা হলো। আপনার প্রকৃত মোট সঞ্চয় এখন ৳$updatedTotalActive। এভাবেই এগিয়ে যান!"
            }
          }
        _liveGreetingText.value = fallback
        repository.addAiMessage(
          role = "model",
          text = fallback,
          contextTag = if (isLowSave) "low_savings_check" else "deposit_reaction",
        )
        _chatUiState.value = AiChatUiState.Idle
        _liveReaction.value =
          AiLiveReaction(
            titleBn = titleBn,
            text = fallback,
            isError = true,
            badgeBn = badgeBn,
            autoSavedSummaryBn = autoSavedSummaryBn,
            isDeveloperMentorPersona = isDevMentor,
          )
      }
    }
  }

  fun dismissLiveReaction() {
    _liveReaction.value = null
  }

  /**
   * Handles 1-tap quick action buttons inside the automatic launch check-in popup.
   */
  fun handleQuickChipOnDialog(
    label: String,
    mainUiState: MainUiState,
    financeUiState: FinanceUiState? = null,
    onExecuteAutoAction: suspend (AiAutoAction) -> String?,
    isDeveloperAccount: Boolean = false,
    activeUserName: String = "",
  ) {
    _liveReaction.value = null
    sendMessage(
      userText = label,
      mainUiState = mainUiState,
      financeUiState = financeUiState,
      onExecuteAutoAction = onExecuteAutoAction,
      isDeveloperAccount = isDeveloperAccount,
      activeUserName = activeUserName,
    )
  }

  /**
   * Sends chat message AND runs autonomous AI action parsing (auto-save money, complete 365 box,
   * update cash in hand, or empathetic skip) directly into Room DB before replying!
   */
  fun sendMessage(
    userText: String,
    mainUiState: MainUiState,
    financeUiState: FinanceUiState? = null,
    onExecuteAutoAction: suspend (AiAutoAction) -> String? = { null },
    isDeveloperAccount: Boolean = false,
    activeUserName: String = "",
  ) {
    val clean = userText.trim()
    if (clean.isEmpty() || _chatUiState.value is AiChatUiState.Loading || _chatUiState.value is AiChatUiState.Streaming) {
      return
    }

    viewModelScope.launch {
      val historyBeforeSend = repository.getAiMessagesOnce()
      val memories = repository.getAiMemoriesOnce()
      val personality = AiPersonality.fromId(mainUiState.settings.aiPersonalityId)
      val baseSnapshot =
        mainUiState.toAiFinancialSnapshot(
          financeUiState = financeUiState,
          isDeveloperAccount = isDeveloperAccount,
          activeUserName = activeUserName,
        )

      repository.addAiMessage(role = "user", text = clean, contextTag = "chat")
      _chatUiState.value = AiChatUiState.Loading

      try {
        // 1. Parse autonomous action intent from natural Bengali/English message
        val autoAction = aiService.parseAutoAction(clean, baseSnapshot)
        var actionSummaryBn: String? = null
        var effectiveSnapshot = baseSnapshot
        var augmentedMessage = clean

        if (autoAction.type != AiAutoActionType.NONE) {
          actionSummaryBn = onExecuteAutoAction(autoAction)
          if (!actionSummaryBn.isNullOrBlank()) {
            _events.tryEmit(actionSummaryBn)
          }
          when (autoAction.type) {
            AiAutoActionType.SAVE_MONEY -> {
              effectiveSnapshot =
                baseSnapshot.copy(
                  todaySaved = baseSnapshot.todaySaved + autoAction.saveAmount,
                  actualSavedTotal = baseSnapshot.actualSavedTotal + autoAction.saveAmount,
                  actualSavedAllChallenges = baseSnapshot.actualSavedAllChallenges + autoAction.saveAmount,
                  remainingTarget = (baseSnapshot.remainingTarget - autoAction.saveAmount).coerceAtLeast(0),
                  todayAvailable =
                    if (autoAction.availableAmount > 0) autoAction.availableAmount
                    else baseSnapshot.todayAvailable,
                )
              augmentedMessage =
                "$clean\n[AUTO-ACTION ALREADY EXECUTED]: Saved ৳${autoAction.saveAmount} automatically to database. New actual total is ৳${effectiveSnapshot.actualSavedTotal}. Confirm warmly!"
            }
            AiAutoActionType.SAVE_365_BOX -> {
              augmentedMessage =
                "$clean\n[AUTO-ACTION RESULT]: ${actionSummaryBn ?: "Attempted 365-box completion."}"
            }
            AiAutoActionType.UPDATE_AVAILABLE -> {
              effectiveSnapshot = baseSnapshot.copy(todayAvailable = autoAction.availableAmount)
              augmentedMessage =
                "$clean\n[AUTO-ACTION ALREADY EXECUTED]: Updated today's cash in hand to ৳${autoAction.availableAmount}. Suggest an affordable safe saving amount without forcing."
            }
            AiAutoActionType.SKIP_TODAY -> {
              augmentedMessage =
                "$clean\n[AUTO-ACTION NOTE]: User cannot save today. Respond warmly with zero pressure."
            }
            AiAutoActionType.NONE -> Unit
          }
        }

        // 2. Generate grounded streaming reply using updated real balances
        val reply =
          aiService.streamChatReply(
            userMessage = augmentedMessage,
            historyMessages = historyBeforeSend,
            personality = personality,
            snapshot = effectiveSnapshot,
            memories = memories,
            onPartialText = { partial ->
              _chatUiState.value = AiChatUiState.Streaming(partial)
            },
          )

        if (reply.isNotBlank()) {
          val finalReply =
            if (!actionSummaryBn.isNullOrBlank()) "$actionSummaryBn\n\n$reply" else reply
          _liveGreetingText.value = reply
          repository.addAiMessage(role = "model", text = finalReply, contextTag = "chat")
          _chatUiState.value = AiChatUiState.Idle
        } else {
          val fallbackMsg = AiSavingsFriendService.friendlyUnavailableMessage("খালি উত্তর এসেছে")
          _chatUiState.value = AiChatUiState.Error(fallbackMsg, isFriendlyOfflineFallback = true)
          repository.addAiMessage(
            role = "model",
            text = fallbackMsg,
            contextTag = "error",
            isError = true,
          )
        }

        // 3. Automatically extract lasting memory facts in background
        launch {
          val extracted = aiService.extractMemoryFromUserMessage(clean)
          if (extracted != null) {
            repository.addAiMemory(extracted.category, extracted.content)
            _events.tryEmit("সঞ্চয় বন্ধু মনে রেখেছে: ${extracted.content}")
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI chat timed out", e)
        val msg = AiSavingsFriendService.friendlyUnavailableMessage("সময় শেষ হয়ে গেছে")
        _chatUiState.value = AiChatUiState.Error(msg, isFriendlyOfflineFallback = true)
        repository.addAiMessage(role = "model", text = msg, contextTag = "error", isError = true)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "AI chat failed", e)
        val detail = e.localizedMessage?.take(80)
        val msg = AiSavingsFriendService.friendlyUnavailableMessage(detail)
        _chatUiState.value = AiChatUiState.Error(msg, isFriendlyOfflineFallback = true)
        repository.addAiMessage(role = "model", text = msg, contextTag = "error", isError = true)
      }
    }
  }

  fun generateMonthlyAiAnalysis(
    report: MonthlyFinancialReport,
    userName: String,
    onUpdate: (text: String, loading: Boolean) -> Unit,
  ) {
    viewModelScope.launch {
      onUpdate("", true)
      try {
        val memories = repository.getAiMemoriesOnce()
        val result =
          aiService.streamMonthlyFinancialReport(
            report = report,
            userName = userName,
            memories = memories,
            onPartialText = { partial -> onUpdate(partial, true) },
          )
        onUpdate(result.ifBlank { "এই মাসের জন্য পর্যাপ্ত তথ্য পাওয়া যায়নি।" }, false)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Monthly AI report failed", e)
        onUpdate(
          AiSavingsFriendService.friendlyUnavailableMessage(e.localizedMessage?.take(60)),
          false,
        )
      }
    }
  }

  fun generateDailyAiInsight(
    report: DailyFinancialReport,
    userName: String,
    onUpdate: (text: String, loading: Boolean) -> Unit,
  ) {
    viewModelScope.launch {
      onUpdate("", true)
      try {
        val result =
          aiService.streamDailyInsight(
            report = report,
            userName = userName,
            onPartialText = { partial -> onUpdate(partial, true) },
          )
        onUpdate(result, false)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Daily AI insight failed", e)
        onUpdate(
          AiSavingsFriendService.friendlyUnavailableMessage(e.localizedMessage?.take(60)),
          false,
        )
      }
    }
  }

  fun analyzeWithdrawalRequest(
    requestedAmount: Int,
    reason: String,
    extraContext: String,
    impact: com.example.domain.WithdrawalImpactResult,
    mainUiState: MainUiState,
    financeUiState: FinanceUiState? = null,
    onResult: (Result<com.example.domain.WithdrawalAiAnalysis>) -> Unit,
  ) {
    viewModelScope.launch {
      try {
        val snapshot = mainUiState.toAiFinancialSnapshot(financeUiState)
        val memories = repository.getAiMemoriesOnce()
        val analysis =
          aiService.analyzeWithdrawalRequest(
            requestedAmount = requestedAmount,
            reason = reason,
            extraContext = extraContext,
            impact = impact,
            snapshot = snapshot,
            memories = memories,
          )
        onResult(Result.success(analysis))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Withdrawal AI analysis failed", e)
        onResult(Result.failure(e))
      }
    }
  }

  fun dismissError() {
    if (_chatUiState.value is AiChatUiState.Error) {
      _chatUiState.value = AiChatUiState.Idle
    }
  }

  fun clearConversation() {
    viewModelScope.launch {
      repository.clearAiMessages()
      repository.addAiMessage(
        role = "model",
        text = AiSavingsFriendService.DEFAULT_GREETING_BN,
        contextTag = "daily_greeting",
      )
      _chatUiState.value = AiChatUiState.Idle
      _events.tryEmit("কথোপকথন পরিষ্কার করা হয়েছে")
    }
  }

  fun setPersonality(personality: AiPersonality) {
    viewModelScope.launch {
      repository.setAiPersonalityId(AiPersonality.AUTO.id)
      _events.tryEmit("AI পার্সোনালিটি সর্বদা অটো মোডে সক্রিয় আছে")
    }
  }

  fun addMemory(category: AiMemoryCategory, content: String) {
    viewModelScope.launch {
      repository.addAiMemory(category, content)
      _events.tryEmit("নতুন মেমরি সেভ হয়েছে")
    }
  }

  fun updateMemory(id: Long, category: AiMemoryCategory, content: String) {
    viewModelScope.launch {
      repository.updateAiMemory(id, category, content)
      _events.tryEmit("মেমরি আপডেট হয়েছে")
    }
  }

  fun deleteMemory(id: Long) {
    viewModelScope.launch {
      repository.deleteAiMemory(id)
      _events.tryEmit("মেমরি মুছে ফেলা হয়েছে")
    }
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return AiFriendViewModel(application) as T
    }
  }
}
