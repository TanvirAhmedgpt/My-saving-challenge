package com.example

import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AppLanguage
import com.example.domain.FinanceReportEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceReportEngineTest {

  @Test
  fun availableBalanceFormula_keepsSavingsSeparateWithoutDoubleCounting() {
    val incomes = listOf(
      IncomeEntity(id = 1, amount = 1000, categoryId = "salary", dateKey = "2026-12-29"),
    )
    val expenses = listOf(
      ExpenseEntity(id = 1, amount = 400, categoryId = "food", dateKey = "2026-12-29"),
    )
    val savings = listOf(
      TransactionEntity(id = 1, challengeId = 1, amount = 300, methodId = "daily_fixed", dateKey = "2026-12-29"),
    )

    val available =
      FinanceReportEngine.calculateAvailableBalance(
        openingBalance = 500,
        incomes = incomes,
        expenses = expenses,
        confirmedSavings = savings,
      )
    assertEquals(800, available) // 500 + 1000 - 400 - 300 = 800

    val report =
      FinanceReportEngine.buildDailyReport(
        dateKey = "2026-12-29",
        openingBalance = 0,
        incomes = incomes,
        expenses = expenses,
        confirmedSavings = savings,
        customCategories = emptyList(),
        language = AppLanguage.BN,
      )
    assertEquals(1000, report.totalIncome)
    assertEquals(400, report.totalExpense)
    assertEquals(300, report.totalSavings)
    assertEquals(300, report.availableBalanceCumulative)
    assertEquals(30, report.savingsRatePercent)
  }

  @Test
  fun monthlyReport_detectsHighestCategoryAndBudgetAlerts() {
    val expenses = listOf(
      ExpenseEntity(id = 1, amount = 4500, categoryId = "food", dateKey = "2026-12-05"),
      ExpenseEntity(id = 2, amount = 1000, categoryId = "food", dateKey = "2026-12-10"),
      ExpenseEntity(id = 3, amount = 1700, categoryId = "transport", dateKey = "2026-12-12"),
    )
    val budgets = listOf(
      MonthlyBudgetEntity(monthKey = "2026-12", categoryId = "food", limitAmount = 5000),
      MonthlyBudgetEntity(monthKey = "2026-12", categoryId = "transport", limitAmount = 2000),
    )

    val monthly =
      FinanceReportEngine.buildMonthlyReport(
        year = 2026,
        month1Based = 12,
        openingBalance = 0,
        incomes = emptyList(),
        expenses = expenses,
        confirmedSavings = emptyList(),
        budgets = budgets,
        customCategories = emptyList(),
        language = AppLanguage.BN,
      )
    assertEquals("food", monthly.highestCategory?.categoryId)
    assertEquals(5500, monthly.highestCategory?.amount)
    val foodBudget = monthly.budgetItems.first { it.categoryId == "food" }
    val transBudget = monthly.budgetItems.first { it.categoryId == "transport" }
    assertTrue(foodBudget.isExceeded) // 5500 / 5000 = 110%
    assertTrue(transBudget.isApproaching) // 1700 / 2000 = 85%
  }

  @Test
  fun yearlyReport_calculatesGrowthPercent() {
    val savings = listOf(
      TransactionEntity(id = 1, challengeId = 1, amount = 10000, methodId = "daily_fixed", dateKey = "2025-05-01"),
      TransactionEntity(id = 2, challengeId = 1, amount = 12500, methodId = "daily_fixed", dateKey = "2026-06-01"),
    )
    val yearly =
      FinanceReportEngine.buildYearlyReport(
        year = 2026,
        incomes = emptyList(),
        expenses = emptyList(),
        confirmedSavings = savings,
        customCategories = emptyList(),
        language = AppLanguage.BN,
      )
    assertEquals(12500, yearly.totalSavings)
    assertEquals(25, yearly.savingsGrowthPercent)
  }
}
