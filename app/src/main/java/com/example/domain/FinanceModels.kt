package com.example.domain

import com.example.data.local.CustomCategoryEntity

enum class IncomeCategory(
  val id: String,
  val labelBn: String,
  val labelEn: String,
  val colorHex: Long,
) {
  SALARY("salary", "বেতন", "Salary", 0xFF10B981),
  BUSINESS("business", "ব্যবসা", "Business", 0xFF38BDF8),
  FREELANCING("freelancing", "ফ্রিল্যান্সিং", "Freelancing", 0xFF818CF8),
  ONLINE("online", "অনলাইন আয়", "Online Income", 0xFF2DD4BF),
  GIFT("gift", "উপহার", "Gift", 0xFFF59E0B),
  OTHER("other_income", "অন্যান্য আয়", "Other Income", 0xFF94A3B8);

  companion object {
    fun fromId(id: String): IncomeCategory? = entries.firstOrNull { it.id == id }

    fun displayLabel(
      categoryId: String,
      customCategories: List<CustomCategoryEntity>,
      language: AppLanguage,
    ): String {
      val std = fromId(categoryId)
      if (std != null) return if (language == AppLanguage.BN) std.labelBn else std.labelEn
      if (categoryId.startsWith("custom_")) {
        val customId = categoryId.removePrefix("custom_").toLongOrNull()
        val match = customCategories.firstOrNull { it.id == customId }
        if (match != null) return match.name
      }
      return categoryId.removePrefix("custom_")
    }
  }
}

enum class ExpenseCategory(
  val id: String,
  val labelBn: String,
  val labelEn: String,
  val colorHex: Long,
) {
  FOOD("food", "খাবার", "Food", 0xFFFB7185),
  TRANSPORT("transport", "যাতায়াত", "Transportation", 0xFF38BDF8),
  SHOPPING("shopping", "কেনাকাটা", "Shopping", 0xFFC084FC),
  FAMILY("family", "পরিবার", "Family", 0xFFF59E0B),
  MOBILE_NET("mobile_net", "মোবাইল ও ইন্টারনেট", "Mobile & Internet", 0xFF2DD4BF),
  BILLS("bills", "বিদ্যুৎ ও বিল", "Electricity & Bills", 0xFFF97316),
  EDUCATION("education", "শিক্ষা", "Education", 0xFF60A5FA),
  MEDICAL("medical", "চিকিৎসা", "Medical", 0xFFEF4444),
  ENTERTAINMENT("entertainment", "বিনোদন", "Entertainment", 0xFFA78BFA),
  BUSINESS("biz_expense", "ব্যবসা", "Business", 0xFF34D399),
  OTHER("other_expense", "অন্যান্য খরচ", "Other Expenses", 0xFF94A3B8);

  companion object {
    fun fromId(id: String): ExpenseCategory? = entries.firstOrNull { it.id == id }

    fun displayLabel(
      categoryId: String,
      customCategories: List<CustomCategoryEntity>,
      language: AppLanguage,
    ): String {
      val std = fromId(categoryId)
      if (std != null) return if (language == AppLanguage.BN) std.labelBn else std.labelEn
      if (categoryId.startsWith("custom_")) {
        val customId = categoryId.removePrefix("custom_").toLongOrNull()
        val match = customCategories.firstOrNull { it.id == customId }
        if (match != null) return match.name
      }
      return categoryId.removePrefix("custom_")
    }

    fun colorFor(categoryId: String): Long {
      fromId(categoryId)?.let { return it.colorHex }
      val fallbackPalette = listOf(0xFF14B8A6, 0xFFEAB308, 0xFFEC4899, 0xFF6366F1, 0xFF84CC16)
      return fallbackPalette[(categoryId.hashCode() and 0x7FFFFFFF) % fallbackPalette.size]
    }
  }
}

enum class PaymentMethod(
  val id: String,
  val labelBn: String,
  val labelEn: String,
) {
  CASH("cash", "নগদ", "Cash"),
  BKASH("bkash", "বিকাশ", "bKash"),
  NAGAD("nagad", "নগদ অ্যাপ", "Nagad"),
  BANK("bank", "ব্যাংক", "Bank"),
  CARD("card", "কার্ড", "Card"),
  OTHER("other", "অন্যান্য", "Other");

  companion object {
    fun fromId(id: String): PaymentMethod = entries.firstOrNull { it.id == id } ?: CASH
  }
}

enum class FinanceLedgerType {
  INCOME,
  EXPENSE,
  SAVINGS,
}

data class LedgerEntry(
  val uniqueKey: String,
  val rawId: Long,
  val type: FinanceLedgerType,
  val amount: Int,
  val title: String,
  val subtitle: String,
  val categoryId: String,
  val paymentMethodId: String = "",
  val dateKey: String,
  val timestamp: Long,
  val note: String,
)

data class CategoryBreakdown(
  val categoryId: String,
  val label: String,
  val amount: Int,
  val percent: Float,
  val colorHex: Long,
  val count: Int,
)

data class BudgetStatusItem(
  val monthKey: String,
  val categoryId: String,
  val label: String,
  val spentAmount: Int,
  val limitAmount: Int,
  val usagePercent: Int,
  val isApproaching: Boolean, // >= 80% && < 100%
  val isExceeded: Boolean, // >= 100%
  val colorHex: Long,
)

data class DailyFinancialReport(
  val dateKey: String,
  val totalIncome: Int,
  val totalExpense: Int,
  val totalSavings: Int,
  val netDayFlow: Int,
  val availableBalanceCumulative: Int,
  val savingsRatePercent: Int,
  val prevDayIncome: Int,
  val prevDayExpense: Int,
  val prevDaySavings: Int,
  val expenseDiffFromPrevDay: Int,
  val categoryBreakdown: List<CategoryBreakdown>,
  val entries: List<LedgerEntry>,
)

data class MonthlyPeriodComparisonPoint(
  val label: String,
  val monthKey: String,
  val income: Int,
  val expense: Int,
  val savings: Int,
)

data class MonthlyFinancialReport(
  val year: Int,
  val month: Int, // 1..12
  val monthKey: String, // yyyy-MM
  val totalIncome: Int,
  val totalExpense: Int,
  val totalSavings: Int,
  val netSavingsPlusBalance: Int,
  val availableBalance: Int,
  val highestCategory: CategoryBreakdown?,
  val lowestCategory: CategoryBreakdown?,
  val avgDailyExpense: Int,
  val avgDailySavings: Int,
  val savingsRatePercent: Int,
  val prevMonthIncome: Int,
  val prevMonthExpense: Int,
  val prevMonthSavings: Int,
  val expenseChangePercentVsPrev: Int?, // null if prev == 0
  val categoryBreakdown: List<CategoryBreakdown>,
  val dailyExpenseTrend: List<DailyChartPoint>,
  val dailySavingsTrend: List<DailyChartPoint>,
  val recentMonthsComparison: List<MonthlyPeriodComparisonPoint>,
  val budgetItems: List<BudgetStatusItem>,
  val frequentSmallExpensesNote: String,
  val transactionCount: Int,
)

data class YearlyFinancialReport(
  val year: Int,
  val totalIncome: Int,
  val totalExpense: Int,
  val totalSavings: Int,
  val highestSpendingMonth: MonthlyPeriodComparisonPoint?,
  val lowestSpendingMonth: MonthlyPeriodComparisonPoint?,
  val prevYearSavings: Int,
  val savingsGrowthPercent: Int?, // null if prevYearSavings == 0
  val monthlyBreakdown: List<MonthlyPeriodComparisonPoint>,
  val categoryBreakdown: List<CategoryBreakdown>,
)
