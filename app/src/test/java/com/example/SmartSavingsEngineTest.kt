package com.example

import com.example.data.local.TransactionEntity
import com.example.domain.SmartSavingsEngine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartSavingsEngineTest {

  @Test
  fun challenge365SumIs66795() {
    val sum = (1..365).sum()
    assertEquals(66795, sum)
    assertEquals(SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL, sum)
  }

  @Test
  fun smartSuggestionMatchesExampleAndProtectsEssentials() {
    val result =
      SmartSavingsEngine.calculateSmartSuggestion(
        availableToday = 200,
        targetAmount = 50000,
        savedSoFar = 20000,
        totalTargetDays = 150,
        completedDaysCount = 0,
      )
    assertEquals(200, result.dailyTargetNeeded)
    assertEquals(100, result.suggestedAmount)
    assertEquals(100, result.remainingAfterSave)
    assertTrue(result.isTightBudget)
  }

  @Test
  fun zeroAvailableCashNeverForcesSaving() {
    val result =
      SmartSavingsEngine.calculateSmartSuggestion(
        availableToday = 0,
        targetAmount = 50000,
        savedSoFar = 10000,
        totalTargetDays = 100,
        completedDaysCount = 10,
      )
    assertEquals(0, result.suggestedAmount)
    assertEquals(0, result.remainingAfterSave)
  }

  @Test
  fun streakCalculationCountsConsecutiveDays() {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val today = fmt.format(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = fmt.format(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val twoDaysAgo = fmt.format(cal.time)

    val txs =
      listOf(
        TransactionEntity(challengeId = 1, amount = 100, methodId = "daily_fixed", dateKey = today),
        TransactionEntity(
          challengeId = 1,
          amount = 50,
          methodId = "daily_fixed",
          dateKey = yesterday,
        ),
        TransactionEntity(
          challengeId = 1,
          amount = 75,
          methodId = "daily_fixed",
          dateKey = twoDaysAgo,
        ),
      )

    assertEquals(3, SmartSavingsEngine.calculateStreak(txs))
  }
}
