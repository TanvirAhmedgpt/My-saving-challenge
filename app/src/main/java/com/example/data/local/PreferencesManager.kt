package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "savings_prefs")

class PreferencesManager(private val context: Context) {
  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val LANGUAGE = stringPreferencesKey("language")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val REMINDER_HOUR = intPreferencesKey("reminder_hour")
    val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    val CUSTOM_REMINDER_MESSAGE = stringPreferencesKey("custom_reminder_message")
    val TODAY_AVAILABLE_DATE = stringPreferencesKey("today_available_date")
    val TODAY_AVAILABLE_AMOUNT = intPreferencesKey("today_available_amount")
    val ACTIVE_CHALLENGE_ID = longPreferencesKey("active_challenge_id")
    val LAST_REMINDER_DATE = stringPreferencesKey("last_reminder_date")
    val AI_PERSONALITY_ID = stringPreferencesKey("ai_personality_id")
    val LAST_LOW_SAVINGS_ASKED_DATE = stringPreferencesKey("last_low_savings_asked_date")
    val OPENING_BALANCE = intPreferencesKey("opening_balance")
    val DAILY_REPORT_ENABLED = booleanPreferencesKey("daily_report_enabled")
    val DAILY_REPORT_HOUR = intPreferencesKey("daily_report_hour")
    val DAILY_REPORT_MINUTE = intPreferencesKey("daily_report_minute")
    val PROACTIVE_MORNING_ENABLED = booleanPreferencesKey("proactive_morning_enabled")
    val MORNING_HOUR = intPreferencesKey("morning_hour")
    val MORNING_MINUTE = intPreferencesKey("morning_minute")
    val GENTLE_FOLLOWUP_ENABLED = booleanPreferencesKey("gentle_followup_enabled")
    val WEEKLY_REVIEW_ENABLED = booleanPreferencesKey("weekly_review_enabled")
    val MONTHLY_REVIEW_ENABLED = booleanPreferencesKey("monthly_review_enabled")
  }

  val settingsFlow: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      UserSettings(
        onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        language =
          if (prefs[Keys.LANGUAGE] == AppLanguage.EN.name) AppLanguage.EN else AppLanguage.BN,
        isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
        reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
        customReminderMessage =
          prefs[Keys.CUSTOM_REMINDER_MESSAGE]
            ?: "💰 আজকের সঞ্চয়ের সময়! আজ তোমার হাতে কত টাকা আছে? তোমার ভবিষ্যতের জন্য একটু হলেও জমাও।",
        todayAvailableDate = prefs[Keys.TODAY_AVAILABLE_DATE] ?: "",
        todayAvailableAmount = prefs[Keys.TODAY_AVAILABLE_AMOUNT] ?: 0,
        activeChallengeId = prefs[Keys.ACTIVE_CHALLENGE_ID] ?: 1L,
        lastReminderDate = prefs[Keys.LAST_REMINDER_DATE] ?: "",
        aiPersonalityId = prefs[Keys.AI_PERSONALITY_ID] ?: "auto",
        lastLowSavingsAskedDate = prefs[Keys.LAST_LOW_SAVINGS_ASKED_DATE] ?: "",
        openingBalance = prefs[Keys.OPENING_BALANCE] ?: 0,
        dailyReportEnabled = prefs[Keys.DAILY_REPORT_ENABLED] ?: true,
        dailyReportHour = prefs[Keys.DAILY_REPORT_HOUR] ?: 21,
        dailyReportMinute = prefs[Keys.DAILY_REPORT_MINUTE] ?: 0,
        proactiveMorningEnabled = prefs[Keys.PROACTIVE_MORNING_ENABLED] ?: true,
        morningHour = prefs[Keys.MORNING_HOUR] ?: 8,
        morningMinute = prefs[Keys.MORNING_MINUTE] ?: 30,
        gentleFollowUpEnabled = prefs[Keys.GENTLE_FOLLOWUP_ENABLED] ?: true,
        weeklyReviewEnabled = prefs[Keys.WEEKLY_REVIEW_ENABLED] ?: true,
        monthlyReviewEnabled = prefs[Keys.MONTHLY_REVIEW_ENABLED] ?: true,
      )
    }

  suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setDarkTheme(isDark: Boolean) {
    context.dataStore.edit { it[Keys.DARK_THEME] = isDark }
  }

  suspend fun setNotificationSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    message: String,
  ) {
    context.dataStore.edit {
      it[Keys.NOTIFICATIONS_ENABLED] = enabled
      it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
      it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
      it[Keys.CUSTOM_REMINDER_MESSAGE] = message
    }
  }

  suspend fun setTodayAvailable(dateKey: String, amount: Int) {
    context.dataStore.edit {
      it[Keys.TODAY_AVAILABLE_DATE] = dateKey
      it[Keys.TODAY_AVAILABLE_AMOUNT] = amount.coerceAtLeast(0)
    }
  }

  suspend fun setActiveChallengeId(challengeId: Long) {
    context.dataStore.edit { it[Keys.ACTIVE_CHALLENGE_ID] = challengeId }
  }

  suspend fun setLastReminderDate(dateKey: String) {
    context.dataStore.edit { it[Keys.LAST_REMINDER_DATE] = dateKey }
  }

  suspend fun setAiPersonalityId(personalityId: String) {
    context.dataStore.edit { it[Keys.AI_PERSONALITY_ID] = personalityId }
  }

  suspend fun setLastLowSavingsAskedDate(dateKey: String) {
    context.dataStore.edit { it[Keys.LAST_LOW_SAVINGS_ASKED_DATE] = dateKey }
  }

  suspend fun setOpeningBalance(amount: Int) {
    context.dataStore.edit { it[Keys.OPENING_BALANCE] = amount.coerceAtLeast(0) }
  }

  suspend fun setDailyReportNotificationSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
  ) {
    context.dataStore.edit {
      it[Keys.DAILY_REPORT_ENABLED] = enabled
      it[Keys.DAILY_REPORT_HOUR] = hour.coerceIn(0, 23)
      it[Keys.DAILY_REPORT_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun setProactiveCompanionSettings(
    morningEnabled: Boolean,
    morningHour: Int,
    morningMinute: Int,
    gentleFollowUpEnabled: Boolean,
    weeklyReviewEnabled: Boolean,
    monthlyReviewEnabled: Boolean,
  ) {
    context.dataStore.edit {
      it[Keys.PROACTIVE_MORNING_ENABLED] = morningEnabled
      it[Keys.MORNING_HOUR] = morningHour.coerceIn(0, 23)
      it[Keys.MORNING_MINUTE] = morningMinute.coerceIn(0, 59)
      it[Keys.GENTLE_FOLLOWUP_ENABLED] = gentleFollowUpEnabled
      it[Keys.WEEKLY_REVIEW_ENABLED] = weeklyReviewEnabled
      it[Keys.MONTHLY_REVIEW_ENABLED] = monthlyReviewEnabled
    }
  }

  suspend fun restoreAllSettings(settings: UserSettings) {
    context.dataStore.edit {
      it[Keys.ONBOARDING_COMPLETED] = settings.onboardingCompleted
      it[Keys.LANGUAGE] = settings.language.name
      it[Keys.DARK_THEME] = settings.isDarkTheme
      it[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
      it[Keys.REMINDER_HOUR] = settings.reminderHour
      it[Keys.REMINDER_MINUTE] = settings.reminderMinute
      it[Keys.CUSTOM_REMINDER_MESSAGE] = settings.customReminderMessage
      it[Keys.ACTIVE_CHALLENGE_ID] = settings.activeChallengeId
      it[Keys.AI_PERSONALITY_ID] = settings.aiPersonalityId
      it[Keys.OPENING_BALANCE] = settings.openingBalance
      it[Keys.DAILY_REPORT_ENABLED] = settings.dailyReportEnabled
      it[Keys.DAILY_REPORT_HOUR] = settings.dailyReportHour
      it[Keys.DAILY_REPORT_MINUTE] = settings.dailyReportMinute
      it[Keys.PROACTIVE_MORNING_ENABLED] = settings.proactiveMorningEnabled
      it[Keys.MORNING_HOUR] = settings.morningHour
      it[Keys.MORNING_MINUTE] = settings.morningMinute
      it[Keys.GENTLE_FOLLOWUP_ENABLED] = settings.gentleFollowUpEnabled
      it[Keys.WEEKLY_REVIEW_ENABLED] = settings.weeklyReviewEnabled
      it[Keys.MONTHLY_REVIEW_ENABLED] = settings.monthlyReviewEnabled
    }
  }
}
