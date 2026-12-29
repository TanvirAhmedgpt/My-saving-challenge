package com.example.domain

enum class AppLanguage {
  BN,
  EN,
}

enum class SavingsMethod(val id: String) {
  CHALLENGE_365("challenge_365"),
  DAILY_FIXED("daily_fixed"),
  FLEXIBLE_DAILY("flexible_daily"),
  CUSTOM_TARGET("custom_target");

  companion object {
    fun fromId(id: String): SavingsMethod = entries.firstOrNull { it.id == id } ?: CHALLENGE_365
  }
}

enum class ChallengeStatus(val id: String) {
  ACTIVE("active"),
  PAUSED("paused"),
  COMPLETED("completed");

  companion object {
    fun fromId(id: String): ChallengeStatus = entries.firstOrNull { it.id == id } ?: ACTIVE
  }
}

enum class TransactionStatus(val id: String) {
  COMPLETED("completed"),
  EDITED("edited");

  companion object {
    fun fromId(id: String): TransactionStatus = entries.firstOrNull { it.id == id } ?: COMPLETED
  }
}

data class UserSettings(
  val userName: String = "মোহাম্মদ তানভীর আহমেদ",
  val userNameEn: String = "Mohammad Tanvir Ahmed",
  val onboardingCompleted: Boolean = false,
  val language: AppLanguage = AppLanguage.BN,
  val isDarkTheme: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val reminderHour: Int = 20,
  val reminderMinute: Int = 0,
  val customReminderMessage: String =
    "💰 আজকের সঞ্চয়ের সময়! আজ তোমার হাতে কত টাকা আছে? তোমার ভবিষ্যতের জন্য একটু হলেও জমাও।",
  val todayAvailableDate: String = "",
  val todayAvailableAmount: Int = 0,
  val activeChallengeId: Long = 1L,
  val lastReminderDate: String = "",
  val aiPersonalityId: String = "auto",
  val lastLowSavingsAskedDate: String = "",
  val openingBalance: Int = 0,
  val dailyReportEnabled: Boolean = true,
  val dailyReportHour: Int = 21,
  val dailyReportMinute: Int = 0,
  val proactiveMorningEnabled: Boolean = true,
  val morningHour: Int = 8,
  val morningMinute: Int = 30,
  val gentleFollowUpEnabled: Boolean = true,
  val weeklyReviewEnabled: Boolean = true,
  val monthlyReviewEnabled: Boolean = true,
)

data class SmartSuggestionResult(
  val availableToday: Int,
  val suggestedAmount: Int,
  val remainingAfterSave: Int,
  val dailyTargetNeeded: Int,
  val estimatedCompletionDays: Int,
  val estimatedCompletionDateFormatted: String,
  val adviceBn: String,
  val adviceEn: String,
  val isTightBudget: Boolean,
)

data class AchievementBadge(
  val id: String,
  val titleBn: String,
  val titleEn: String,
  val descBn: String,
  val descEn: String,
  val unlocked: Boolean,
  val progressText: String,
)

data class DailyChartPoint(
  val dateKey: String,
  val label: String,
  val amount: Int,
)

data class MonthlyChartPoint(
  val monthKey: String,
  val label: String,
  val amount: Int,
)
