package com.example.domain

import com.example.data.local.CustomCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure, deterministic financial calculation engine.
 *
 * CRITICAL ACCOUNTING RULE:
 *   Available Balance = Opening Balance + Income - Expenses - Actual Confirmed Savings Transfers.
 * Savings transfers are NEVER mixed into expenses, and zero unrecorded values are invented.
 */
object FinanceReportEngine {

  private val BN_MONTHS =
    listOf(
      "জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন",
      "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে",
    )
  private val EN_MONTHS =
    listOf(
      "Jan", "Feb", "Mar", "Apr", "May", "Jun",
      "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

  fun formatMonthKey(year: Int, month1Based: Int): String =
    String.format(Locale.US, "%04d-%02d", year, month1Based.coerceIn(1, 12))

  fun currentYearMonth(): Pair<Int, Int> {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
  }

  fun monthDisplayName(year: Int, month1Based: Int, language: AppLanguage): String {
    val idx = (month1Based - 1).coerceIn(0, 11)
    val m = if (language == AppLanguage.BN) BN_MONTHS[idx] else EN_MONTHS[idx]
    return "$m $year"
  }

  fun shortMonthName(month1Based: Int, language: AppLanguage): String {
    val idx = (month1Based - 1).coerceIn(0, 11)
    return if (language == AppLanguage.BN) BN_MONTHS[idx] else EN_MONTHS[idx]
  }

  fun shiftDateKey(dateKey: String, deltaDays: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = runCatching { fmt.parse(dateKey) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply {
      time = parsed
      add(Calendar.DAY_OF_YEAR, deltaDays)
    }
    return fmt.format(cal.time)
  }

  fun shiftYearMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month1Based - 1)
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, deltaMonths)
    }
    return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
  }

  fun calculateAvailableBalance(
    openingBalance: Int,
    incomes: List<IncomeEntity>,
    expenses: List<ExpenseEntity>,
    confirmedSavings: List<TransactionEntity>,
    upToDateKeyInclusive: String? = null,
  ): Int {
    val incSum =
      incomes
        .filter { !it.isDeleted && (upToDateKeyInclusive == null || it.dateKey <= upToDateKeyInclusive) }
        .sumOf { it.amount }
    val expSum =
      expenses
        .filter { !it.isDeleted && (upToDateKeyInclusive == null || it.dateKey <= upToDateKeyInclusive) }
        .sumOf { it.amount }
    val savSum =
      confirmedSavings
        .filter { !it.isDeleted && (upToDateKeyInclusive == null || it.dateKey <= upToDateKeyInclusive) }
        .sumOf { it.amount }
    return openingBalance + incSum - expSum - savSum
  }

  fun buildExpenseBreakdown(
    expenses: List<ExpenseEntity>,
    customCategories: List<CustomCategoryEntity>,
    language: AppLanguage,
  ): List<CategoryBreakdown> {
    val active = expenses.filter { !it.isDeleted && it.amount > 0 }
    val total = active.sumOf { it.amount }
    if (total <= 0) return emptyList()
    return active
      .groupBy { it.categoryId }
      .map { (catId, list) ->
        val amt = list.sumOf { it.amount }
        CategoryBreakdown(
          categoryId = catId,
          label = ExpenseCategory.displayLabel(catId, customCategories, language),
          amount = amt,
          percent = (amt * 100f) / total.toFloat(),
          colorHex = ExpenseCategory.colorFor(catId),
          count = list.size,
        )
      }
      .sortedByDescending { it.amount }
  }

  fun buildDailyReport(
    dateKey: String,
    openingBalance: Int,
    incomes: List<IncomeEntity>,
    expenses: List<ExpenseEntity>,
    confirmedSavings: List<TransactionEntity>,
    customCategories: List<CustomCategoryEntity>,
    language: AppLanguage,
  ): DailyFinancialReport {
    val dayIncomes = incomes.filter { !it.isDeleted && it.dateKey == dateKey }
    val dayExpenses = expenses.filter { !it.isDeleted && it.dateKey == dateKey }
    val daySavings = confirmedSavings.filter { !it.isDeleted && it.dateKey == dateKey }

    val totalInc = dayIncomes.sumOf { it.amount }
    val totalExp = dayExpenses.sumOf { it.amount }
    val totalSav = daySavings.sumOf { it.amount }
    val savingsRate = if (totalInc > 0) ((totalSav * 100f) / totalInc).roundToInt() else 0

    val prevKey = shiftDateKey(dateKey, -1)
    val prevInc = incomes.filter { !it.isDeleted && it.dateKey == prevKey }.sumOf { it.amount }
    val prevExp = expenses.filter { !it.isDeleted && it.dateKey == prevKey }.sumOf { it.amount }
    val prevSav =
      confirmedSavings.filter { !it.isDeleted && it.dateKey == prevKey }.sumOf { it.amount }

    val cumulativeAvail =
      calculateAvailableBalance(
        openingBalance = openingBalance,
        incomes = incomes,
        expenses = expenses,
        confirmedSavings = confirmedSavings,
        upToDateKeyInclusive = dateKey,
      )

    val ledger = mutableListOf<LedgerEntry>()
    dayIncomes.forEach { inc ->
      val catLabel = IncomeCategory.displayLabel(inc.categoryId, customCategories, language)
      ledger.add(
        LedgerEntry(
          uniqueKey = "inc_${inc.id}",
          rawId = inc.id,
          type = FinanceLedgerType.INCOME,
          amount = inc.amount,
          title = catLabel,
          subtitle = inc.note.ifBlank { if (language == AppLanguage.BN) "আয়" else "Income" },
          categoryId = inc.categoryId,
          dateKey = inc.dateKey,
          timestamp = inc.timestamp,
          note = inc.note,
        )
      )
    }
    dayExpenses.forEach { exp ->
      val catLabel = ExpenseCategory.displayLabel(exp.categoryId, customCategories, language)
      val pay = PaymentMethod.fromId(exp.paymentMethodId)
      val payLabel = if (language == AppLanguage.BN) pay.labelBn else pay.labelEn
      ledger.add(
        LedgerEntry(
          uniqueKey = "exp_${exp.id}",
          rawId = exp.id,
          type = FinanceLedgerType.EXPENSE,
          amount = exp.amount,
          title = catLabel,
          subtitle = if (exp.note.isNotBlank()) "$payLabel • ${exp.note}" else payLabel,
          categoryId = exp.categoryId,
          paymentMethodId = exp.paymentMethodId,
          dateKey = exp.dateKey,
          timestamp = exp.timestamp,
          note = exp.note,
        )
      )
    }
    daySavings.forEach { sav ->
      ledger.add(
        LedgerEntry(
          uniqueKey = "sav_${sav.id}",
          rawId = sav.id,
          type = FinanceLedgerType.SAVINGS,
          amount = sav.amount,
          title = if (language == AppLanguage.BN) "সঞ্চয় ট্রান্সফার" else "Savings Transfer",
          subtitle = sav.note.ifBlank { if (language == AppLanguage.BN) "চ্যালেঞ্জ জমা" else "Confirmed deposit" },
          categoryId = "savings_transfer",
          dateKey = sav.dateKey,
          timestamp = sav.timestamp,
          note = sav.note,
        )
      )
    }
    ledger.sortByDescending { it.timestamp }

    return DailyFinancialReport(
      dateKey = dateKey,
      totalIncome = totalInc,
      totalExpense = totalExp,
      totalSavings = totalSav,
      netDayFlow = totalInc - totalExp - totalSav,
      availableBalanceCumulative = cumulativeAvail,
      savingsRatePercent = savingsRate,
      prevDayIncome = prevInc,
      prevDayExpense = prevExp,
      prevDaySavings = prevSav,
      expenseDiffFromPrevDay = totalExp - prevExp,
      categoryBreakdown = buildExpenseBreakdown(dayExpenses, customCategories, language),
      entries = ledger,
    )
  }

  fun buildBudgetStatusList(
    monthKey: String,
    expensesInMonth: List<ExpenseEntity>,
    budgets: List<MonthlyBudgetEntity>,
    customCategories: List<CustomCategoryEntity>,
    language: AppLanguage,
  ): List<BudgetStatusItem> {
    val monthBudgets = budgets.filter { it.monthKey == monthKey && it.limitAmount > 0 }
    if (monthBudgets.isEmpty()) return emptyList()
    val spentMap =
      expensesInMonth
        .filter { !it.isDeleted }
        .groupBy { it.categoryId }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
    return monthBudgets
      .map { b ->
        val spent = spentMap[b.categoryId] ?: 0
        val pct = ((spent * 100f) / b.limitAmount.toFloat()).roundToInt()
        BudgetStatusItem(
          monthKey = monthKey,
          categoryId = b.categoryId,
          label = ExpenseCategory.displayLabel(b.categoryId, customCategories, language),
          spentAmount = spent,
          limitAmount = b.limitAmount,
          usagePercent = pct,
          isApproaching = pct in 80..99,
          isExceeded = pct >= 100,
          colorHex = ExpenseCategory.colorFor(b.categoryId),
        )
      }
      .sortedByDescending { it.usagePercent }
  }

  fun buildMonthlyReport(
    year: Int,
    month1Based: Int,
    openingBalance: Int,
    incomes: List<IncomeEntity>,
    expenses: List<ExpenseEntity>,
    confirmedSavings: List<TransactionEntity>,
    budgets: List<MonthlyBudgetEntity>,
    customCategories: List<CustomCategoryEntity>,
    language: AppLanguage,
  ): MonthlyFinancialReport {
    val monthKey = formatMonthKey(year, month1Based)
    val monthIncomes = incomes.filter { !it.isDeleted && it.dateKey.startsWith(monthKey) }
    val monthExpenses = expenses.filter { !it.isDeleted && it.dateKey.startsWith(monthKey) }
    val monthSavings = confirmedSavings.filter { !it.isDeleted && it.dateKey.startsWith(monthKey) }

    val totalInc = monthIncomes.sumOf { it.amount }
    val totalExp = monthExpenses.sumOf { it.amount }
    val totalSav = monthSavings.sumOf { it.amount }

    val (prevY, prevM) = shiftYearMonth(year, month1Based, -1)
    val prevKey = formatMonthKey(prevY, prevM)
    val prevInc = incomes.filter { !it.isDeleted && it.dateKey.startsWith(prevKey) }.sumOf { it.amount }
    val prevExp = expenses.filter { !it.isDeleted && it.dateKey.startsWith(prevKey) }.sumOf { it.amount }
    val prevSav =
      confirmedSavings.filter { !it.isDeleted && it.dateKey.startsWith(prevKey) }.sumOf { it.amount }

    val expChangePct =
      if (prevExp > 0) (((totalExp - prevExp) * 100f) / prevExp.toFloat()).roundToInt() else null

    val breakdown = buildExpenseBreakdown(monthExpenses, customCategories, language)
    val highestCat = breakdown.firstOrNull()
    val lowestCat = if (breakdown.size > 1) breakdown.lastOrNull() else breakdown.firstOrNull()

    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month1Based - 1)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val (nowY, nowM) = currentYearMonth()
    val elapsedDays =
      when {
        year == nowY && month1Based == nowM -> Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        else -> daysInMonth
      }

    val avgDailyExp = (totalExp.toFloat() / elapsedDays.toFloat()).roundToInt()
    val avgDailySav = (totalSav.toFloat() / elapsedDays.toFloat()).roundToInt()
    val savingsRate = if (totalInc > 0) ((totalSav * 100f) / totalInc.toFloat()).roundToInt() else 0

    // Daily trends across the selected month (grouped cleanly)
    val expByDay = monthExpenses.groupBy { it.dateKey }.mapValues { it.value.sumOf { e -> e.amount } }
    val savByDay = monthSavings.groupBy { it.dateKey }.mapValues { it.value.sumOf { s -> s.amount } }
    val dailyExpenseTrend = mutableListOf<DailyChartPoint>()
    val dailySavingsTrend = mutableListOf<DailyChartPoint>()
    val maxDayToPlot = if (year == nowY && month1Based == nowM) elapsedDays else daysInMonth
    for (day in 1..maxDayToPlot) {
      val dKey = String.format(Locale.US, "%s-%02d", monthKey, day)
      dailyExpenseTrend.add(DailyChartPoint(dKey, "$day", expByDay[dKey] ?: 0))
      dailySavingsTrend.add(DailyChartPoint(dKey, "$day", savByDay[dKey] ?: 0))
    }

    // Last 6 months comparison ending at selected month
    val comparison = mutableListOf<MonthlyPeriodComparisonPoint>()
    for (offset in -5..0) {
      val (y, m) = shiftYearMonth(year, month1Based, offset)
      val mKey = formatMonthKey(y, m)
      comparison.add(
        MonthlyPeriodComparisonPoint(
          label = shortMonthName(m, language),
          monthKey = mKey,
          income = incomes.filter { !it.isDeleted && it.dateKey.startsWith(mKey) }.sumOf { it.amount },
          expense = expenses.filter { !it.isDeleted && it.dateKey.startsWith(mKey) }.sumOf { it.amount },
          savings =
            confirmedSavings.filter { !it.isDeleted && it.dateKey.startsWith(mKey) }.sumOf { it.amount },
        )
      )
    }

    val smallExpenses = monthExpenses.filter { it.amount in 1..150 }
    val smallNote =
      if (smallExpenses.size >= 5) {
        val sumSmall = smallExpenses.sumOf { it.amount }
        if (language == AppLanguage.BN) {
          "ছোট ছোট খরচ (৳১৫০ বা তার কম): ${smallExpenses.size} বার, মোট ৳$sumSmall"
        } else {
          "Frequent small expenses (≤৳150): ${smallExpenses.size} times, total ৳$sumSmall"
        }
      } else {
        ""
      }

    val availTotal =
      calculateAvailableBalance(openingBalance, incomes, expenses, confirmedSavings)

    return MonthlyFinancialReport(
      year = year,
      month = month1Based,
      monthKey = monthKey,
      totalIncome = totalInc,
      totalExpense = totalExp,
      totalSavings = totalSav,
      netSavingsPlusBalance = totalInc - totalExp,
      availableBalance = availTotal,
      highestCategory = highestCat,
      lowestCategory = lowestCat,
      avgDailyExpense = avgDailyExp,
      avgDailySavings = avgDailySav,
      savingsRatePercent = savingsRate,
      prevMonthIncome = prevInc,
      prevMonthExpense = prevExp,
      prevMonthSavings = prevSav,
      expenseChangePercentVsPrev = expChangePct,
      categoryBreakdown = breakdown,
      dailyExpenseTrend = dailyExpenseTrend,
      dailySavingsTrend = dailySavingsTrend,
      recentMonthsComparison = comparison,
      budgetItems = buildBudgetStatusList(monthKey, monthExpenses, budgets, customCategories, language),
      frequentSmallExpensesNote = smallNote,
      transactionCount = monthIncomes.size + monthExpenses.size + monthSavings.size,
    )
  }

  fun buildYearlyReport(
    year: Int,
    incomes: List<IncomeEntity>,
    expenses: List<ExpenseEntity>,
    confirmedSavings: List<TransactionEntity>,
    customCategories: List<CustomCategoryEntity>,
    language: AppLanguage,
  ): YearlyFinancialReport {
    val yearPrefix = "$year-"
    val yIncomes = incomes.filter { !it.isDeleted && it.dateKey.startsWith(yearPrefix) }
    val yExpenses = expenses.filter { !it.isDeleted && it.dateKey.startsWith(yearPrefix) }
    val ySavings = confirmedSavings.filter { !it.isDeleted && it.dateKey.startsWith(yearPrefix) }

    val totalInc = yIncomes.sumOf { it.amount }
    val totalExp = yExpenses.sumOf { it.amount }
    val totalSav = ySavings.sumOf { it.amount }

    val monthly = (1..12).map { m ->
      val mKey = formatMonthKey(year, m)
      MonthlyPeriodComparisonPoint(
        label = shortMonthName(m, language),
        monthKey = mKey,
        income = yIncomes.filter { it.dateKey.startsWith(mKey) }.sumOf { it.amount },
        expense = yExpenses.filter { it.dateKey.startsWith(mKey) }.sumOf { it.amount },
        savings = ySavings.filter { it.dateKey.startsWith(mKey) }.sumOf { it.amount },
      )
    }

    val monthsWithExpense = monthly.filter { it.expense > 0 }
    val highestMonth = monthsWithExpense.maxByOrNull { it.expense }
    val lowestMonth = monthsWithExpense.minByOrNull { it.expense }

    val prevPrefix = "${year - 1}-"
    val prevYearSavings =
      confirmedSavings.filter { !it.isDeleted && it.dateKey.startsWith(prevPrefix) }.sumOf { it.amount }
    val growthPct =
      if (prevYearSavings > 0) {
        (((totalSav - prevYearSavings) * 100f) / prevYearSavings.toFloat()).roundToInt()
      } else null

    return YearlyFinancialReport(
      year = year,
      totalIncome = totalInc,
      totalExpense = totalExp,
      totalSavings = totalSav,
      highestSpendingMonth = highestMonth,
      lowestSpendingMonth = lowestMonth,
      prevYearSavings = prevYearSavings,
      savingsGrowthPercent = growthPct,
      monthlyBreakdown = monthly,
      categoryBreakdown = buildExpenseBreakdown(yExpenses, customCategories, language),
    )
  }

  /**
   * Formats a grounded Bengali daily AI report notification message using ONLY real records.
   */
  fun formatDailyReportNotificationBn(report: DailyFinancialReport): String {
    val closing =
      when {
        report.totalIncome == 0 && report.totalExpense == 0 && report.totalSavings == 0 ->
          "আজ এখনো কোনো আয় বা খরচ এন্ট্রি হয়নি। সময় পেলে হিসাব লিখে রাখুন!"
        report.totalExpense == 0 && report.totalSavings > 0 ->
          "দারুণ! আজ কোনো খরচ না করে ৳${report.totalSavings} সঞ্চয় করেছেন!"
        report.totalIncome > 0 && report.totalExpense <= report.totalIncome ->
          "আজকের খরচ ভালোভাবে নিয়ন্ত্রণ করেছেন। এভাবেই চালিয়ে যান!"
        report.totalExpense > report.totalIncome && report.totalIncome > 0 ->
          "আজ আয়ের চেয়ে খরচ বেশি হয়েছে। কাল একটু সতর্কভাবে বাজেট করলে ভালো হবে।"
        else ->
          "আজকের সব হিসাব সুন্দরভাবে সংরক্ষিত হয়েছে। আগামীকালের জন্য শুভকামনা!"
      }

    return """
স্যার, আজকের রিপোর্ট:

মোট আয়: ৳${report.totalIncome}
মোট খরচ: ৳${report.totalExpense}
মোট সঞ্চয়: ৳${report.totalSavings}
অবশিষ্ট: ৳${report.availableBalanceCumulative}

$closing
""".trimIndent()
  }
}
