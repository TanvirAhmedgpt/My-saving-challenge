package com.example.domain

import com.example.data.local.ChallengeEntity
import com.example.data.local.ChallengeNumberEntity
import com.example.data.local.TransactionEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object SmartSavingsEngine {

  const val CHALLENGE_365_MAX_TOTAL = 66795

  private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)

  fun todayDateKey(): String = dateKeyFormat.format(Date())

  fun formatTaka(amount: Int, language: AppLanguage = AppLanguage.BN): String {
    val formatted = NumberFormat.getNumberInstance(Locale("en", "IN")).format(amount)
    return if (language == AppLanguage.BN) {
      "৳${toBengaliDigitsIfNeeded(formatted, false)}"
    } else {
      "৳$formatted"
    }
  }

  /**
   * User requested: "সম্পূর্ণ UI বাংলা হতে হবে, বাংলা ইংলিশ মিক্স।"
   * Keeping crisp English/standard digits for ৳ amounts makes numbers ultra-readable in fintech UI,
   * while supporting Bengali text labels cleanly.
   */
  private fun toBengaliDigitsIfNeeded(input: String, convert: Boolean): String {
    if (!convert) return input
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString {
      for (ch in input) {
        if (ch in '0'..'9') append(bnDigits[ch - '0']) else append(ch)
      }
    }
  }

  fun calculateSmartSuggestion(
    availableToday: Int,
    targetAmount: Int,
    savedSoFar: Int,
    totalTargetDays: Int,
    completedDaysCount: Int,
  ): SmartSuggestionResult {
    val remainingTarget = max(0, targetAmount - savedSoFar)
    val remainingDays = max(1, totalTargetDays - completedDaysCount)
    val dailyTargetNeeded =
      if (remainingTarget == 0) 0 else ceil(remainingTarget.toDouble() / remainingDays).toInt()

    if (availableToday <= 0) {
      val estDays = if (dailyTargetNeeded > 0) remainingDays else 0
      return SmartSuggestionResult(
        availableToday = 0,
        suggestedAmount = 0,
        remainingAfterSave = 0,
        dailyTargetNeeded = dailyTargetNeeded,
        estimatedCompletionDays = estDays,
        estimatedCompletionDateFormatted = formatFutureDate(estDays),
        adviceBn =
          "তানভীর ভাই, আজ হাতে টাকা কম থাকলে চাপ নেবেন না। জরুরি খরচ আগে রাখুন, কাল আবার চেষ্টা করা যাবে!",
        adviceEn =
          "No pressure today, Tanvir. Prioritize essential expenses first and resume when ready.",
        isTightBudget = true,
      )
    }

    if (remainingTarget == 0) {
      return SmartSuggestionResult(
        availableToday = availableToday,
        suggestedAmount = 0,
        remainingAfterSave = availableToday,
        dailyTargetNeeded = 0,
        estimatedCompletionDays = 0,
        estimatedCompletionDateFormatted = formatFutureDate(0),
        adviceBn = "অভিনন্দন তানভীর! আপনার এই চ্যালেঞ্জের লক্ষ্য পূরণ হয়ে গেছে! 🎉",
        adviceEn = "Congratulations Tanvir! You have already achieved this savings target!",
        isTightBudget = false,
      )
    }

    // Protect essential daily cash: never suggest more than 50% of available money if available <= 1000,
    // or 60% if available > 1000, and round nicely to 5 or 10 Taka increments.
    val safeMaxAffordable =
      when {
        availableToday < 20 -> availableToday / 2
        availableToday <= 500 -> (availableToday * 0.50).roundToInt()
        else -> (availableToday * 0.60).roundToInt()
      }

    var rawSuggested =
      when {
        dailyTargetNeeded <= safeMaxAffordable -> dailyTargetNeeded
        else -> safeMaxAffordable
      }

    rawSuggested = min(rawSuggested, remainingTarget)
    rawSuggested = min(rawSuggested, availableToday)

    val suggested =
      when {
        rawSuggested >= 50 -> ((rawSuggested + 4) / 5) * 5
        rawSuggested >= 10 -> ((rawSuggested + 4) / 5) * 5
        else -> rawSuggested
      }.coerceIn(0, min(availableToday, remainingTarget))

    val remainingCash = max(0, availableToday - suggested)
    val effectivePace = max(1, if (suggested > 0) suggested else max(1, dailyTargetNeeded))
    val newRemainingAfterSave = max(0, remainingTarget - suggested)
    val estDays =
      if (newRemainingAfterSave == 0) 0
      else ceil(newRemainingAfterSave.toDouble() / effectivePace).toInt()

    val isTight = suggested < dailyTargetNeeded
    val adviceBn =
      when {
        suggested == 0 ->
          "আজ হাতে টাকা সীমিত। জরুরি খরচের টাকা রেখে আগামীকাল ছোট অঙ্ক দিয়ে শুরু করুন।"
        isTight ->
          "আজকের ব্যালেন্স অনুযায়ী ৳$suggested জমালে হাতে ৳$remainingCash জরুরি খরচের জন্য নিরাপদ থাকবে।"
        else ->
          "চমৎকার! আজ ৳$suggested জমালে আপনি দৈনিক টার্গেটের চেয়ে এগিয়ে থাকবেন, হাতেও থাকবে ৳$remainingCash।"
      }

    val adviceEn =
      when {
        suggested == 0 ->
          "Cash is tight today. Keep your essentials safe and save a small amount tomorrow."
        isTight ->
          "Saving ৳$suggested keeps ৳$remainingCash safe for essentials while moving forward."
        else ->
          "Great pace! Saving ৳$suggested keeps you on track and leaves ৳$remainingCash in hand."
      }

    return SmartSuggestionResult(
      availableToday = availableToday,
      suggestedAmount = suggested,
      remainingAfterSave = remainingCash,
      dailyTargetNeeded = dailyTargetNeeded,
      estimatedCompletionDays = estDays,
      estimatedCompletionDateFormatted = formatFutureDate(estDays),
      adviceBn = adviceBn,
      adviceEn = adviceEn,
      isTightBudget = isTight,
    )
  }

  fun formatFutureDate(daysFromToday: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
    return fmt.format(cal.time)
  }

  fun calculateStreak(transactions: List<TransactionEntity>): Int {
    if (transactions.isEmpty()) return 0
    val uniqueDates = transactions.map { it.dateKey }.toSet()
    val cal = Calendar.getInstance()
    val todayKey = dateKeyFormat.format(cal.time)

    // Allow streak to stay alive if user hasn't saved today yet but saved yesterday
    if (!uniqueDates.contains(todayKey)) {
      cal.add(Calendar.DAY_OF_YEAR, -1)
      val yesterdayKey = dateKeyFormat.format(cal.time)
      if (!uniqueDates.contains(yesterdayKey)) return 0
    }

    var streak = 0
    while (true) {
      val key = dateKeyFormat.format(cal.time)
      if (uniqueDates.contains(key)) {
        streak++
        cal.add(Calendar.DAY_OF_YEAR, -1)
      } else {
        break
      }
    }
    return streak
  }

  fun buildWeeklyChart(transactions: List<TransactionEntity>): List<DailyChartPoint> {
    val sumsByDate = transactions.groupBy { it.dateKey }.mapValues { entry -> entry.value.sumOf { it.amount } }
    val dayNameFmt = SimpleDateFormat("EEE", Locale.US)
    val result = mutableListOf<DailyChartPoint>()
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    for (i in 0..6) {
      val dateKey = dateKeyFormat.format(cal.time)
      val shortLabel = localizeWeekdayShort(dayNameFmt.format(cal.time))
      result.add(
        DailyChartPoint(
          dateKey = dateKey,
          label = shortLabel,
          amount = sumsByDate[dateKey] ?: 0,
        )
      )
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
  }

  fun buildMonthlyChart(transactions: List<TransactionEntity>): List<MonthlyChartPoint> {
    val sumsByMonth =
      transactions.groupBy { it.dateKey.take(7) }.mapValues { entry -> entry.value.sumOf { it.amount } }
    val monthLabelFmt = SimpleDateFormat("MMM", Locale.US)
    val result = mutableListOf<MonthlyChartPoint>()
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, -5)
    for (i in 0..5) {
      val mKey = monthKeyFormat.format(cal.time)
      result.add(
        MonthlyChartPoint(
          monthKey = mKey,
          label = monthLabelFmt.format(cal.time),
          amount = sumsByMonth[mKey] ?: 0,
        )
      )
      cal.add(Calendar.MONTH, 1)
    }
    return result
  }

  private fun localizeWeekdayShort(en: String): String =
    when (en) {
      "Sat" -> "শনি"
      "Sun" -> "রবি"
      "Mon" -> "সোম"
      "Tue" -> "মঙ্গল"
      "Wed" -> "বুধ"
      "Thu" -> "বৃহ"
      "Fri" -> "শুক্র"
      else -> en
    }

  fun getMotivationalMessage(
    progressPercent: Int,
    streak: Int,
    language: AppLanguage,
  ): String {
    return if (language == AppLanguage.BN) {
      when {
        progressPercent >= 100 ->
          "অসাধারণ তানভীর আহমেদ! আপনি ১০০% লক্ষ্য অর্জন করেছেন — এটি আপনার আর্থিক শৃঙ্খলার জয়! 🏆"
        progressPercent >= 75 ->
          "আর মাত্র একটু বাকি, তানভীর! ফিনিশ লাইন একদম কাছে, ধারাবাহিকতা ধরে রাখুন! 🔥"
        progressPercent >= 50 ->
          "অর্ধেক পথ পেরিয়ে গেছেন তানভীর ভাই! আপনার নিয়মিত সঞ্চয় দারুণ ফল দিচ্ছে। 💪"
        progressPercent >= 25 ->
          "দারুণ শুরু তানভীর! $streak দিনের স্ট্রিক নিয়ে আপনি দুর্দান্ত এগিয়ে যাচ্ছেন! ✨"
        progressPercent > 0 ->
          "প্রতিটি ছোট সঞ্চয়ই বড় স্বপ্ন গড়ার ইট, তানভীর। আজকেও একটু জমাতে ভুলবেন না! 🌱"
        else ->
          "স্বাগতম মোহাম্মদ তানভীর আহমেদ! আজ প্রথম সঞ্চয় দিয়ে আপনার জার্নি শুরু করুন। 🚀"
      }
    } else {
      when {
        progressPercent >= 100 ->
          "Phenomenal work, Tanvir Ahmed! You've hit 100% of your savings goal! 🏆"
        progressPercent >= 75 ->
          "Almost at the finish line, Tanvir! Stay consistent — over 75% complete! 🔥"
        progressPercent >= 50 ->
          "Halfway there, Tanvir! Your daily discipline is compounding beautifully. 💪"
        progressPercent >= 25 ->
          "Strong momentum, Tanvir! Keeping a $streak-day streak builds real wealth. ✨"
        progressPercent > 0 ->
          "Every Taka counts, Tanvir. Small daily deposits build massive freedom! 🌱"
        else ->
          "Welcome Mohammad Tanvir Ahmed! Log your first Taka today to start strong. 🚀"
      }
    }
  }

  fun computeBadges(
    totalSavedAllTime: Int,
    totalTransactions: Int,
    streak: Int,
    completed365Numbers: List<ChallengeNumberEntity>,
    challenges: List<ChallengeEntity>,
  ): List<AchievementBadge> {
    val count365 = completed365Numbers.size
    val anyCompleted = challenges.any { it.statusId == ChallengeStatus.COMPLETED.id }

    return listOf(
      AchievementBadge(
        id = "first_save",
        titleBn = "প্রথম পদক্ষেপ",
        titleEn = "First Step",
        descBn = "প্রথমবার টাকা সেভ করুন",
        descEn = "Log your first savings deposit",
        unlocked = totalTransactions >= 1,
        progressText = "${min(totalTransactions, 1)}/1",
      ),
      AchievementBadge(
        id = "streak_7",
        titleBn = "৭ দিনের ধারাবাহিকতা",
        titleEn = "7-Day Streak",
        descBn = "টানা ৭ দিন সঞ্চয় করুন",
        descEn = "Save 7 days in a row",
        unlocked = streak >= 7,
        progressText = "${min(streak, 7)}/7",
      ),
      AchievementBadge(
        id = "taka_1000",
        titleBn = "হাজার টাকার ক্লাব",
        titleEn = "৳1,000 Club",
        descBn = "মোট ৳১,০০০ সঞ্চয় পূর্ণ করুন",
        descEn = "Save a total of ৳1,000",
        unlocked = totalSavedAllTime >= 1000,
        progressText = "৳${min(totalSavedAllTime, 1000)}/৳1,000",
      ),
      AchievementBadge(
        id = "taka_10000",
        titleBn = "দশ হাজার মাইলফলক",
        titleEn = "৳10,000 Milestone",
        descBn = "মোট ৳১০,০০০ সঞ্চয় অর্জন করুন",
        descEn = "Reach ৳10,000 total saved",
        unlocked = totalSavedAllTime >= 10000,
        progressText = "৳${min(totalSavedAllTime, 10000)}/৳10,000",
      ),
      AchievementBadge(
        id = "club_30_days",
        titleBn = "৩৬৫ চ্যাম্পিয়ন ৩০",
        titleEn = "30 Boxes Filled",
        descBn = "৩৬৫ চ্যালেঞ্জে ৩০টি বক্স পূরণ করুন",
        descEn = "Complete 30 numbers in 365 Challenge",
        unlocked = count365 >= 30,
        progressText = "$count365/30",
      ),
      AchievementBadge(
        id = "goal_finisher",
        titleBn = "লক্ষ্য বিজয়ী",
        titleEn = "Goal Finisher",
        descBn = "যেকোনো ১টি চ্যালেঞ্জ ১০০% সম্পন্ন করুন",
        descEn = "Complete 100% of a savings challenge",
        unlocked = anyCompleted,
        progressText = if (anyCompleted) "1/1" else "0/1",
      ),
    )
  }
}
