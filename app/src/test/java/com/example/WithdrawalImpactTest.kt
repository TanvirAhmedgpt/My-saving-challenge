package com.example

import com.example.domain.WithdrawalImpactCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WithdrawalImpactTest {

  @Test
  fun format12Hour_handlesMidnightNoonAndEvening() {
    assertEquals("12:00 AM", WithdrawalImpactCalculator.format12Hour(0, 0))
    assertEquals("08:30 AM", WithdrawalImpactCalculator.format12Hour(8, 30))
    assertEquals("12:00 PM", WithdrawalImpactCalculator.format12Hour(12, 0))
    assertEquals("08:30 PM", WithdrawalImpactCalculator.format12Hour(20, 30))
    assertEquals("11:45 PM", WithdrawalImpactCalculator.format12Hour(23, 45))
  }

  @Test
  fun calculateImpact_updatesRemainingBalanceAndTargetProtection() {
    val result =
      WithdrawalImpactCalculator.calculateImpact(
        currentSavingsBalance = 2000,
        requestedAmount = 500,
        targetAmount = 10000,
        remainingDays = 100,
      )

    assertEquals(2000, result.currentSavingsBalance)
    assertEquals(500, result.requestedAmount)
    assertEquals(1500, result.remainingBalanceAfter)
    assertEquals(8000, result.previousRemainingTarget)
    assertEquals(8500, result.newRemainingTarget)
    assertEquals(80, result.previousDailyNeeded)
    assertEquals(85, result.newDailyNeeded)
    assertEquals(5, result.extraDailyNeeded)
    assertTrue(result.recoveryPlanBn.contains("৳5"))
  }

  @Test
  fun calculateImpact_clampsRequestToCurrentBalance() {
    val result =
      WithdrawalImpactCalculator.calculateImpact(
        currentSavingsBalance = 300,
        requestedAmount = 1000,
        targetAmount = 5000,
        remainingDays = 50,
      )

    assertEquals(300, result.requestedAmount)
    assertEquals(0, result.remainingBalanceAfter)
    assertEquals(5000, result.newRemainingTarget)
  }
}
