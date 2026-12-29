package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

enum class WithdrawalClassification(
  val id: String,
  val labelBn: String,
  val labelEn: String,
) {
  ESSENTIAL("essential", "জরুরি প্রয়োজন", "Essential Need"),
  IMPORTANT_NON_URGENT(
    "important_non_urgent",
    "গুরুত্বপূর্ণ (জরুরি নয়)",
    "Important (Non-Urgent)",
  ),
  OPTIONAL("optional", "ঐচ্ছিক / অপ্রয়োজনীয়", "Optional Expense");

  companion object {
    fun fromId(id: String): WithdrawalClassification =
      entries.firstOrNull { it.id == id } ?: IMPORTANT_NON_URGENT
  }
}

data class WithdrawalImpactResult(
  val currentSavingsBalance: Int,
  val requestedAmount: Int,
  val remainingBalanceAfter: Int,
  val previousRemainingTarget: Int,
  val newRemainingTarget: Int,
  val targetAmount: Int,
  val remainingDays: Int,
  val previousDailyNeeded: Int,
  val newDailyNeeded: Int,
  val extraDailyNeeded: Int,
  val estimatedCompletionDays: Int,
  val estimatedCompletionDateFormatted: String,
  val recoveryPlanBn: String,
)

data class WithdrawalAiAnalysis(
  val requestedAmount: Int,
  val reason: String,
  val classification: WithdrawalClassification,
  val adviceMessageBn: String,
  val followUpQuestionBn: String,
  val alternativesBn: List<String>,
  val suggestedPartialAmount: Int, // 0 if suggesting to wait completely
  val userDecisionLabel: String = "",
)

object WithdrawalImpactCalculator {
  fun calculateImpact(
    currentSavingsBalance: Int,
    requestedAmount: Int,
    targetAmount: Int,
    remainingDays: Int,
  ): WithdrawalImpactResult {
    val safeBalance = max(0, currentSavingsBalance)
    val safeReq = requestedAmount.coerceIn(0, safeBalance)
    val balAfter = max(0, safeBalance - safeReq)
    val prevRemaining = max(0, targetAmount - safeBalance)
    val newRemaining = max(0, targetAmount - balAfter)
    val safeDays = max(1, remainingDays)

    val prevDaily = if (prevRemaining == 0) 0 else ceil(prevRemaining.toDouble() / safeDays).toInt()
    val newDaily = if (newRemaining == 0) 0 else ceil(newRemaining.toDouble() / safeDays).toInt()
    val extraDaily = max(0, newDaily - prevDaily)

    val pace = max(1, if (prevDaily > 0) prevDaily else newDaily)
    val estDays = if (newRemaining == 0) 0 else ceil(newRemaining.toDouble() / pace).toInt()
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, estDays) }
    val estDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(cal.time)

    val recovery =
      when {
        safeReq == 0 -> "সঞ্চয়ে কোনো প্রভাব পড়বে না।"
        extraDaily > 0 ->
          "লক্ষ্য পূরণে আগামী $safeDays দিন দৈনিক অতিরিক্ত ৳$extraDaily করে জমালেই (মোট ৳$newDaily/দিন) সময়মতো লক্ষ্যে পৌঁছাতে পারবেন।"
        else ->
          "পরবর্তী কয়েক দিনে সামান্য বাড়তি জমা করলে সহজেই ঘাটতি পূরণ হয়ে যাবে।"
      }

    return WithdrawalImpactResult(
      currentSavingsBalance = safeBalance,
      requestedAmount = safeReq,
      remainingBalanceAfter = balAfter,
      previousRemainingTarget = prevRemaining,
      newRemainingTarget = newRemaining,
      targetAmount = targetAmount,
      remainingDays = safeDays,
      previousDailyNeeded = prevDaily,
      newDailyNeeded = newDaily,
      extraDailyNeeded = extraDaily,
      estimatedCompletionDays = estDays,
      estimatedCompletionDateFormatted = estDate,
      recoveryPlanBn = recovery,
    )
  }

  /**
   * Formats 24-hour (0..23, 0..59) time into crisp 12-hour AM/PM string (e.g. "08:30 AM").
   */
  fun format12Hour(hour24: Int, minute: Int): String {
    val safeH = hour24.coerceIn(0, 23)
    val safeM = minute.coerceIn(0, 59)
    val isPm = safeH >= 12
    val h12 =
      when {
        safeH == 0 -> 12
        safeH > 12 -> safeH - 12
        else -> safeH
      }
    return String.format(Locale.US, "%02d:%02d %s", h12, safeM, if (isPm) "PM" else "AM")
  }
}
