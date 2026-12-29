package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.domain.AppLanguage
import com.example.domain.DailyFinancialReport
import com.example.domain.ExpenseCategory
import com.example.domain.FinanceLedgerType
import com.example.domain.FinanceReportEngine
import com.example.domain.LedgerEntry
import com.example.domain.MonthlyFinancialReport
import com.example.domain.YearlyFinancialReport
import com.example.ui.components.BudgetUsageProgressBar
import com.example.ui.components.ExpenseCategoryPieChart
import com.example.ui.components.GlassFintechCard
import com.example.ui.components.IncomeExpenseComparisonChart
import com.example.ui.components.TrendLineChart
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun LazyListScope.dailyReportContent(
  report: DailyFinancialReport,
  aiInsight: String,
  isAiLoading: Boolean,
  language: AppLanguage,
  onPrevDay: () -> Unit,
  onNextDay: () -> Unit,
  onGenerateAiInsight: () -> Unit,
  onExportPdf: () -> Unit,
  onEditEntry: (LedgerEntry) -> Unit,
  onDeleteEntry: (LedgerEntry) -> Unit,
) {
  val isBn = language == AppLanguage.BN

  item {
    PeriodSwitcherBar(
      label = report.dateKey,
      onPrev = onPrevDay,
      onNext = onNextDay,
      onExportPdf = onExportPdf,
    )
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isBn) "দৈনিক আর্থিক রিপোর্ট" else "Daily Financial Report",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SmallReportKpi(Modifier.weight(1f), if (isBn) "মোট আয়" else "Income", "৳${report.totalIncome}", EmeraldBright)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "মোট খরচ" else "Expense", "৳${report.totalExpense}", CoralError)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "সঞ্চয়" else "Savings", "৳${report.totalSavings}", GoldAccent)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isBn) "সঞ্চয় হার: ${report.savingsRatePercent}%" else "Savings rate: ${report.savingsRatePercent}%",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldBright,
            fontWeight = FontWeight.SemiBold,
          )
          val diff = report.expenseDiffFromPrevDay
          val diffText =
            if (isBn) {
              when {
                diff > 0 -> "গতকালের চেয়ে +৳$diff বেশি খরচ"
                diff < 0 -> "গতকালের চেয়ে ৳${-diff} কম খরচ"
                else -> "গতকালের সমান খরচ"
              }
            } else {
              when {
                diff > 0 -> "+৳$diff vs yesterday"
                diff < 0 -> "-৳${-diff} vs yesterday"
                else -> "Same as yesterday"
              }
            }
          Text(
            text = diffText,
            style = MaterialTheme.typography.labelSmall,
            color = if (diff > 0) CoralError else SkyInfo,
          )
        }
      }
    }
  }

  // AI Daily Insight Card
  item {
    AiAnalystCard(
      title = if (isBn) "AI দৈনিক বিশ্লেষণ" else "AI Daily Insight",
      text = aiInsight,
      isLoading = isAiLoading,
      buttonLabel = if (isBn) "আজকের রিপোর্ট বিশ্লেষণ করুন" else "Analyze Today",
      onClick = onGenerateAiInsight,
    )
  }

  if (report.categoryBreakdown.isNotEmpty()) {
    item {
      GlassFintechCard {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = if (isBn) "খরচের খাতভিত্তিক বিভাজন" else "Expense Breakdown",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(10.dp))
          ExpenseCategoryPieChart(report.categoryBreakdown, report.totalExpense)
        }
      }
    }
  }

  item {
    Text(
      text = if (isBn) "দিনের সকল লেনদেন (${report.entries.size})" else "Daily Transactions (${report.entries.size})",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(top = 4.dp),
    )
  }

  if (report.entries.isEmpty()) {
    item {
      GlassFintechCard {
        Text(
          text =
            if (isBn) "এই তারিখে এখনো কোনো আয়, খরচ বা সঞ্চয় এন্ট্রি নেই।"
            else "No income, expense, or savings entries recorded on this date.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(18.dp),
        )
      }
    }
  } else {
    items(report.entries, key = { it.uniqueKey }) { entry ->
      LedgerRowItem(
        entry = entry,
        onEdit = { onEditEntry(entry) },
        onDelete = { onDeleteEntry(entry) },
      )
    }
  }
}

fun LazyListScope.monthlyReportContent(
  report: MonthlyFinancialReport,
  aiAnalysis: String,
  isAiLoading: Boolean,
  language: AppLanguage,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onGenerateAiAnalysis: () -> Unit,
  onExportPdf: () -> Unit,
) {
  val isBn = language == AppLanguage.BN
  val periodTitle = FinanceReportEngine.monthDisplayName(report.year, report.month, language)

  item {
    PeriodSwitcherBar(
      label = periodTitle,
      onPrev = onPrevMonth,
      onNext = onNextMonth,
      onExportPdf = onExportPdf,
    )
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isBn) "মাসিক আর্থিক সারসংক্ষেপ" else "Monthly Summary",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SmallReportKpi(Modifier.weight(1f), if (isBn) "আয়" else "Income", "৳${report.totalIncome}", EmeraldBright)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "খরচ" else "Expense", "৳${report.totalExpense}", CoralError)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "সঞ্চয়" else "Savings", "৳${report.totalSavings}", GoldAccent)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SmallReportKpi(Modifier.weight(1f), if (isBn) "দৈনিক গড় খরচ" else "Avg Exp/Day", "৳${report.avgDailyExpense}", SkyInfo)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "দৈনিক গড় সঞ্চয়" else "Avg Sav/Day", "৳${report.avgDailySavings}", EmeraldPrimary)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "সঞ্চয় হার" else "Save Rate", "${report.savingsRatePercent}%", GoldAccent)
        }

        report.highestCategory?.let { hi ->
          Text(
            text = if (isBn) "সর্বোচ্চ খরচের খাত: ${hi.label} (৳${hi.amount})" else "Highest: ${hi.label} (৳${hi.amount})",
            style = MaterialTheme.typography.bodySmall,
            color = CoralError,
            fontWeight = FontWeight.SemiBold,
          )
        }
        report.lowestCategory?.let { lo ->
          Text(
            text = if (isBn) "সর্বনিম্ন খরচের খাত: ${lo.label} (৳${lo.amount})" else "Lowest: ${lo.label} (৳${lo.amount})",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldBright,
          )
        }
        report.expenseChangePercentVsPrev?.let { pct ->
          val msg =
            if (isBn) {
              if (pct >= 0) "গত মাসের তুলনায় খরচ $pct% বেড়েছে (গত মাস: ৳${report.prevMonthExpense})"
              else "গত মাসের তুলনায় খরচ ${-pct}% কমেছে! (গত মাস: ৳${report.prevMonthExpense})"
            } else {
              if (pct >= 0) "Expenses up $pct% vs last month (৳${report.prevMonthExpense})"
              else "Expenses down ${-pct}% vs last month (৳${report.prevMonthExpense})"
            }
          Text(text = msg, style = MaterialTheme.typography.labelMedium, color = if (pct > 0) GoldAccent else EmeraldBright)
        }
        if (report.frequentSmallExpensesNote.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = GoldAccent.copy(alpha = 0.14f),
          ) {
            Text(
              text = "💡 ${report.frequentSmallExpensesNote}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }
  }

  // Monthly AI Report
  item {
    AiAnalystCard(
      title = if (isBn) "মাসিক AI আর্থিক রিপোর্ট" else "Monthly AI Report",
      text = aiAnalysis,
      isLoading = isAiLoading,
      buttonLabel = if (isBn) "AI মাসিক বিশ্লেষণ তৈরি করুন" else "Generate AI Monthly Report",
      onClick = onGenerateAiAnalysis,
    )
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = if (isBn) "আয় বনাম খরচ বনাম সঞ্চয় (৬ মাস)" else "Income vs Expense vs Savings (6 Months)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        IncomeExpenseComparisonChart(report.recentMonthsComparison)
      }
    }
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = if (isBn) "ক্যাটাগরি অনুযায়ী খরচ (পাই চার্ট)" else "Expense Category Pie Chart",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        ExpenseCategoryPieChart(report.categoryBreakdown, report.totalExpense)
      }
    }
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = if (isBn) "দৈনিক খরচের ধারা" else "Daily Spending Trend",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TrendLineChart(
          points = report.dailyExpenseTrend,
          lineColor = CoralError,
          emptyText = if (isBn) "এই মাসে কোনো খরচ এন্ট্রি হয়নি" else "No expenses this month",
        )
      }
    }
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = if (isBn) "মাসিক সঞ্চয়ের ধারা" else "Monthly Savings Trend",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TrendLineChart(
          points = report.dailySavingsTrend,
          lineColor = EmeraldBright,
          emptyText = if (isBn) "এই মাসে এখনো নিশ্চিত সঞ্চয় নেই" else "No confirmed savings this month",
        )
      }
    }
  }
}

fun LazyListScope.yearlyReportContent(
  report: YearlyFinancialReport,
  language: AppLanguage,
  onPrevYear: () -> Unit,
  onNextYear: () -> Unit,
  onExportPdf: () -> Unit,
) {
  val isBn = language == AppLanguage.BN

  item {
    PeriodSwitcherBar(
      label = "${report.year}",
      onPrev = onPrevYear,
      onNext = onNextYear,
      onExportPdf = onExportPdf,
    )
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isBn) "বার্ষিক আর্থিক রিপোর্ট (${report.year})" else "Yearly Report (${report.year})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SmallReportKpi(Modifier.weight(1f), if (isBn) "বার্ষিক আয়" else "Income", "৳${report.totalIncome}", EmeraldBright)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "বার্ষিক খরচ" else "Expense", "৳${report.totalExpense}", CoralError)
          SmallReportKpi(Modifier.weight(1f), if (isBn) "বার্ষিক সঞ্চয়" else "Savings", "৳${report.totalSavings}", GoldAccent)
        }
        report.highestSpendingMonth?.let {
          Text(
            text = if (isBn) "সর্বোচ্চ খরচের মাস: ${it.label} (৳${it.expense})" else "Highest Month: ${it.label} (৳${it.expense})",
            style = MaterialTheme.typography.bodySmall,
            color = CoralError,
          )
        }
        report.lowestSpendingMonth?.let {
          Text(
            text = if (isBn) "সর্বনিম্ন খরচের মাস: ${it.label} (৳${it.expense})" else "Lowest Month: ${it.label} (৳${it.expense})",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldBright,
          )
        }
        report.savingsGrowthPercent?.let {
          Text(
            text = if (isBn) "সঞ্চয় প্রবৃদ্ধি: ${if (it >= 0) "+$it%" else "$it%"} (গত বছর: ৳${report.prevYearSavings})"
            else "Savings growth: ${if (it >= 0) "+$it%" else "$it%"}",
            style = MaterialTheme.typography.labelMedium,
            color = if (it >= 0) EmeraldBright else CoralError,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = if (isBn) "মাসওয়ারি তুলনা চার্ট (১২ মাস)" else "12-Month Comparison",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        IncomeExpenseComparisonChart(report.monthlyBreakdown)
      }
    }
  }

  item {
    GlassFintechCard {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = if (isBn) "বার্ষিক খরচের খাতসমূহ" else "Yearly Category Breakdown",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        ExpenseCategoryPieChart(report.categoryBreakdown, report.totalExpense)
      }
    }
  }
}

fun LazyListScope.budgetPlannerContent(
  monthReport: MonthlyFinancialReport,
  allBudgets: List<MonthlyBudgetEntity>,
  customCategories: List<CustomCategoryEntity>,
  language: AppLanguage,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onEditBudget: (categoryId: String, label: String, currentLimit: Int) -> Unit,
) {
  val isBn = language == AppLanguage.BN
  val periodTitle = FinanceReportEngine.monthDisplayName(monthReport.year, monthReport.month, language)
  val monthBudgetMap =
    allBudgets.filter { it.monthKey == monthReport.monthKey }.associateBy { it.categoryId }

  item {
    PeriodSwitcherBar(
      label = periodTitle,
      onPrev = onPrevMonth,
      onNext = onNextMonth,
      onExportPdf = null,
    )
  }

  val alertItems = monthReport.budgetItems.filter { it.isApproaching || it.isExceeded }
  if (alertItems.isNotEmpty()) {
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = CoralError.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = CoralError, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isBn) "বাজেট সতর্কতা (${alertItems.size} টি খাত)" else "Budget Warnings (${alertItems.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = CoralError,
            )
          }
          alertItems.forEach { a ->
            Text(
              text = "• ${a.label}: ৳${a.spentAmount} / ৳${a.limitAmount} (${a.usagePercent}%)",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    }
  }

  if (monthReport.budgetItems.isNotEmpty()) {
    item {
      GlassFintechCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = if (isBn) "সক্রিয় মাসিক বাজেট অগ্রগতি" else "Active Monthly Budget Usage",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          monthReport.budgetItems.forEach { item ->
            BudgetUsageProgressBar(
              item = item,
              modifier = Modifier.clickable {
                onEditBudget(item.categoryId, item.label, item.limitAmount)
              },
            )
          }
        }
      }
    }
  }

  item {
    Text(
      text = if (isBn) "ক্যাটাগরি বাজেট নির্ধারণ করুন (ট্যাপ করে সেট করুন)" else "Tap any category to set monthly budget",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(top = 4.dp),
    )
  }

  val allExpenseCatPairs =
    ExpenseCategory.entries.map { it.id to (if (isBn) it.labelBn else it.labelEn) } +
      customCategories.filter { it.type == "expense" }.map { "custom_${it.id}" to it.name }

  items(allExpenseCatPairs, key = { it.first }) { (catId, label) ->
    val limit = monthBudgetMap[catId]?.limitAmount ?: 0
    val spent = monthReport.categoryBreakdown.firstOrNull { it.categoryId == catId }?.amount ?: 0
    GlassFintechCard(
      modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable {
        onEditBudget(catId, label, limit)
      },
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Text(
            text = if (isBn) "এই মাসে খরচ: ৳$spent" else "Spent this month: ৳$spent",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = if (limit > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (limit > 0) "বাজেট: ৳$limit" else if (isBn) "+ সেট করুন" else "+ Set Limit",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (limit > 0) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PeriodSwitcherBar(
  label: String,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onExportPdf: (() -> Unit)?,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onPrev) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
      }
      Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      IconButton(onClick = onNext) {
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
      }
    }
    if (onExportPdf != null) {
      OutlinedButton(
        onClick = onExportPdf,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("export_pdf_btn"),
      ) {
        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export PDF", tint = CoralError, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("PDF")
      }
    }
  }
}

@Composable
private fun SmallReportKpi(
  modifier: Modifier,
  label: String,
  value: String,
  color: Color,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = color.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun AiAnalystCard(
  title: String,
  text: String,
  isLoading: Boolean,
  buttonLabel: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
    border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      if (text.isNotBlank()) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
      }
      Button(
        onClick = onClick,
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(8.dp))
          Text("AI বিশ্লেষণ করছে...")
        } else {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(buttonLabel, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun LedgerRowItem(
  entry: LedgerEntry,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val (icon, tint, prefix) =
    when (entry.type) {
      FinanceLedgerType.INCOME -> Triple(Icons.Filled.ArrowDownward, EmeraldBright, "+")
      FinanceLedgerType.EXPENSE -> Triple(Icons.Filled.ArrowUpward, CoralError, "-")
      FinanceLedgerType.SAVINGS -> Triple(Icons.Filled.Savings, GoldAccent, "")
    }
  val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date(entry.timestamp))

  GlassFintechCard {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier = Modifier.size(38.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${entry.subtitle} • $timeStr",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "$prefix৳${entry.amount}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = tint,
        )
        if (entry.type != FinanceLedgerType.SAVINGS) {
          IconButton(onClick = onEdit) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp), tint = SkyInfo)
          }
          IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = CoralError)
          }
        }
      }
    }
  }
}
