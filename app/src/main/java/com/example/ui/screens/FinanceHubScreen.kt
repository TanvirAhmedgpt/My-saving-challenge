package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.domain.AppLanguage
import com.example.domain.FinanceLedgerType
import com.example.ui.components.BudgetLimitDialog
import com.example.ui.components.ExpenseEntryDialog
import com.example.ui.components.GlassFintechCard
import com.example.ui.components.IncomeEntryDialog
import com.example.ui.components.OpeningBalanceDialog
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.PdfReportExporter
import kotlinx.coroutines.launch

enum class FinanceSubTab { DAILY, MONTHLY, YEARLY, BUDGETS }

@Composable
fun FinanceHubScreen(
  financeState: FinanceUiState,
  ownerName: String,
  language: AppLanguage,
  monthlyAiAnalysis: String,
  isMonthlyAiLoading: Boolean,
  dailyAiInsight: String,
  isDailyAiLoading: Boolean,
  initialOpenExpenseDialog: Boolean = false,
  initialOpenIncomeDialog: Boolean = false,
  onClearInitialDialogFlags: () -> Unit = {},
  onAddIncome: (amount: Int, categoryId: String, dateKey: String, note: String) -> Unit,
  onUpdateIncome: (id: Long, amount: Int, categoryId: String, dateKey: String, note: String) -> Unit,
  onDeleteIncome: (id: Long) -> Unit,
  onAddExpense: (amount: Int, categoryId: String, paymentMethodId: String, dateKey: String, note: String) -> Unit,
  onUpdateExpense: (id: Long, amount: Int, categoryId: String, paymentMethodId: String, dateKey: String, note: String) -> Unit,
  onDeleteExpense: (id: Long) -> Unit,
  onAddCustomCategory: (type: String, name: String) -> Unit,
  onSetMonthlyBudget: (monthKey: String, categoryId: String, limitAmount: Int) -> Unit,
  onSetOpeningBalance: (Int) -> Unit,
  onShiftDate: (Int) -> Unit,
  onShiftMonth: (Int) -> Unit,
  onShiftYear: (Int) -> Unit,
  onRequestMonthlyAiAnalysis: () -> Unit,
  onRequestDailyAiInsight: () -> Unit,
  onShowMessage: (String) -> Unit,
  onOpenPlanner: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isBn = language == AppLanguage.BN

  var subTab by rememberSaveable { mutableStateOf(FinanceSubTab.DAILY) }
  var showIncomeDialog by remember { mutableStateOf(initialOpenIncomeDialog) }
  var showExpenseDialog by remember { mutableStateOf(initialOpenExpenseDialog) }
  var showOpeningDialog by remember { mutableStateOf(false) }
  var editingIncome by remember { mutableStateOf<IncomeEntity?>(null) }
  var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
  var budgetEditTarget by remember { mutableStateOf<Triple<String, String, Int>?>(null) }
  var pendingPdfType by remember { mutableStateOf<FinanceSubTab?>(null) }

  if (initialOpenIncomeDialog || initialOpenExpenseDialog) {
    onClearInitialDialogFlags()
  }

  val pdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      val type = pendingPdfType
      pendingPdfType = null
      if (uri != null && type != null) {
        scope.launch {
          val result =
            when (type) {
              FinanceSubTab.DAILY ->
                financeState.dailyReport?.let {
                  PdfReportExporter.writeDailyReportPdf(
                    context, uri, it, ownerName, dailyAiInsight, language
                  )
                }
              FinanceSubTab.MONTHLY ->
                financeState.monthlyReport?.let {
                  PdfReportExporter.writeMonthlyReportPdf(
                    context, uri, it, ownerName, monthlyAiAnalysis, language
                  )
                }
              FinanceSubTab.YEARLY ->
                financeState.yearlyReport?.let {
                  PdfReportExporter.writeYearlyReportPdf(context, uri, it, ownerName, language)
                }
              FinanceSubTab.BUDGETS -> null
            }
          if (result?.isSuccess == true) {
            onShowMessage(if (isBn) "✅ PDF রিপোর্ট সফলভাবে সেভ হয়েছে!" else "✅ PDF report saved!")
          } else {
            onShowMessage(if (isBn) "PDF সেভ করতে সমস্যা হয়েছে।" else "Failed to export PDF.")
          }
        }
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Hero Available Balance Card
      item {
        GlassFintechCard(highlighted = true) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = if (isBn) "আয়, খরচ ও আর্থিক রিপোর্ট" else "Income, Expense & Reports",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (isBn) "শুরু + আয় − খরচ − নিশ্চিত সঞ্চয় = অবশিষ্ট"
                    else "Opening + Income − Expense − Savings",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                onClick = { showOpeningDialog = true },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = if (isBn) "শুরু: ৳${financeState.openingBalance}" else "Open: ৳${financeState.openingBalance}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.AccountBalanceWallet,
                contentDescription = null,
                tint = EmeraldBright,
                modifier = Modifier.size(28.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = if (isBn) "প্রকৃত অবশিষ্ট ব্যালেন্স" else "Available Balance",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "৳${financeState.availableBalanceNow}",
                  style = MaterialTheme.typography.headlineMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (financeState.availableBalanceNow >= 0) EmeraldBright else CoralError,
                )
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = {
                  editingIncome = null
                  showIncomeDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("add_income_btn"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBn) "আয় যোগ" else "Income", fontWeight = FontWeight.Bold)
              }
              Button(
                onClick = {
                  editingExpense = null
                  showExpenseDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoralError),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("add_expense_btn"),
              ) {
                Icon(Icons.Filled.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBn) "খরচ যোগ" else "Expense", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Sub-tab selector
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = subTab == FinanceSubTab.DAILY,
            onClick = { subTab = FinanceSubTab.DAILY },
            leadingIcon = { Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(if (isBn) "দৈনিক" else "Daily") },
            modifier = Modifier.testTag("finance_tab_daily"),
          )
          FilterChip(
            selected = subTab == FinanceSubTab.MONTHLY,
            onClick = { subTab = FinanceSubTab.MONTHLY },
            leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(if (isBn) "মাসিক" else "Monthly") },
            modifier = Modifier.testTag("finance_tab_monthly"),
          )
          FilterChip(
            selected = subTab == FinanceSubTab.YEARLY,
            onClick = { subTab = FinanceSubTab.YEARLY },
            leadingIcon = { Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(if (isBn) "বার্ষিক" else "Yearly") },
            modifier = Modifier.testTag("finance_tab_yearly"),
          )
          FilterChip(
            selected = subTab == FinanceSubTab.BUDGETS,
            onClick = { subTab = FinanceSubTab.BUDGETS },
            leadingIcon = { Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = {
              Text(
                if (financeState.budgetAlerts.isNotEmpty()) {
                  if (isBn) "বাজেট (${financeState.budgetAlerts.size}!)" else "Budget (${financeState.budgetAlerts.size}!)"
                } else {
                  if (isBn) "বাজেট" else "Budgets"
                }
              )
            },
            modifier = Modifier.testTag("finance_tab_budgets"),
          )
          OutlinedButton(
            onClick = onOpenPlanner,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (isBn) "সঞ্চয় প্ল্যানার" else "Planner")
          }
        }
      }

      when (subTab) {
        FinanceSubTab.DAILY ->
          financeState.dailyReport?.let { rep ->
            dailyReportContent(
              report = rep,
              aiInsight = dailyAiInsight,
              isAiLoading = isDailyAiLoading,
              language = language,
              onPrevDay = { onShiftDate(-1) },
              onNextDay = { onShiftDate(1) },
              onGenerateAiInsight = onRequestDailyAiInsight,
              onExportPdf = {
                pendingPdfType = FinanceSubTab.DAILY
                pdfLauncher.launch("daily_report_${rep.dateKey}.pdf")
              },
              onEditEntry = { entry ->
                when (entry.type) {
                  FinanceLedgerType.INCOME -> {
                    editingIncome = financeState.incomes.firstOrNull { it.id == entry.rawId }
                    showIncomeDialog = editingIncome != null
                  }
                  FinanceLedgerType.EXPENSE -> {
                    editingExpense = financeState.expenses.firstOrNull { it.id == entry.rawId }
                    showExpenseDialog = editingExpense != null
                  }
                  FinanceLedgerType.SAVINGS -> Unit
                }
              },
              onDeleteEntry = { entry ->
                when (entry.type) {
                  FinanceLedgerType.INCOME -> onDeleteIncome(entry.rawId)
                  FinanceLedgerType.EXPENSE -> onDeleteExpense(entry.rawId)
                  FinanceLedgerType.SAVINGS -> Unit
                }
              },
            )
          }

        FinanceSubTab.MONTHLY ->
          financeState.monthlyReport?.let { rep ->
            monthlyReportContent(
              report = rep,
              aiAnalysis = monthlyAiAnalysis,
              isAiLoading = isMonthlyAiLoading,
              language = language,
              onPrevMonth = { onShiftMonth(-1) },
              onNextMonth = { onShiftMonth(1) },
              onGenerateAiAnalysis = onRequestMonthlyAiAnalysis,
              onExportPdf = {
                pendingPdfType = FinanceSubTab.MONTHLY
                pdfLauncher.launch("monthly_report_${rep.monthKey}.pdf")
              },
            )
          }

        FinanceSubTab.YEARLY ->
          financeState.yearlyReport?.let { rep ->
            yearlyReportContent(
              report = rep,
              language = language,
              onPrevYear = { onShiftYear(-1) },
              onNextYear = { onShiftYear(1) },
              onExportPdf = {
                pendingPdfType = FinanceSubTab.YEARLY
                pdfLauncher.launch("yearly_report_${rep.year}.pdf")
              },
            )
          }

        FinanceSubTab.BUDGETS ->
          financeState.monthlyReport?.let { rep ->
            budgetPlannerContent(
              monthReport = rep,
              allBudgets = financeState.allBudgets,
              customCategories = financeState.customCategories,
              language = language,
              onPrevMonth = { onShiftMonth(-1) },
              onNextMonth = { onShiftMonth(1) },
              onEditBudget = { catId, label, limit ->
                budgetEditTarget = Triple(catId, label, limit)
              },
            )
          }
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
  }

  if (showIncomeDialog) {
    IncomeEntryDialog(
      initial = editingIncome,
      defaultDateKey = financeState.selectedDateKey,
      customCategories = financeState.customCategories,
      language = language,
      onDismiss = {
        showIncomeDialog = false
        editingIncome = null
      },
      onSave = { amount, catId, dateKey, note ->
        val edit = editingIncome
        if (edit == null) onAddIncome(amount, catId, dateKey, note)
        else onUpdateIncome(edit.id, amount, catId, dateKey, note)
        showIncomeDialog = false
        editingIncome = null
      },
      onAddCustomCategory = { name -> onAddCustomCategory("income", name) },
    )
  }

  if (showExpenseDialog) {
    ExpenseEntryDialog(
      initial = editingExpense,
      defaultDateKey = financeState.selectedDateKey,
      customCategories = financeState.customCategories,
      language = language,
      onDismiss = {
        showExpenseDialog = false
        editingExpense = null
      },
      onSave = { amount, catId, pmId, dateKey, note ->
        val edit = editingExpense
        if (edit == null) onAddExpense(amount, catId, pmId, dateKey, note)
        else onUpdateExpense(edit.id, amount, catId, pmId, dateKey, note)
        showExpenseDialog = false
        editingExpense = null
      },
      onAddCustomCategory = { name -> onAddCustomCategory("expense", name) },
    )
  }

  if (showOpeningDialog) {
    OpeningBalanceDialog(
      currentBalance = financeState.openingBalance,
      language = language,
      onDismiss = { showOpeningDialog = false },
      onSave = {
        onSetOpeningBalance(it)
        showOpeningDialog = false
      },
    )
  }

  budgetEditTarget?.let { (catId, label, currentLimit) ->
    val monthKey = financeState.monthlyReport?.monthKey ?: ""
    BudgetLimitDialog(
      categoryLabel = label,
      currentLimit = currentLimit,
      language = language,
      onDismiss = { budgetEditTarget = null },
      onSave = { newLimit ->
        onSetMonthlyBudget(monthKey, catId, newLimit)
        budgetEditTarget = null
      },
    )
  }
}
