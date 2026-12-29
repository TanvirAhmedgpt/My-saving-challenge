package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.SavingsApp
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AppLanguage
import com.example.domain.BudgetStatusItem
import com.example.domain.DailyFinancialReport
import com.example.domain.FinanceReportEngine
import com.example.domain.MonthlyFinancialReport
import com.example.domain.SmartSavingsEngine
import com.example.domain.UserSettings
import com.example.domain.YearlyFinancialReport
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceUiState(
  val isLoaded: Boolean = false,
  val openingBalance: Int = 0,
  val availableBalanceNow: Int = 0,
  val todayIncome: Int = 0,
  val todayExpense: Int = 0,
  val todaySavings: Int = 0,
  val selectedDateKey: String = SmartSavingsEngine.todayDateKey(),
  val selectedMonthYear: Pair<Int, Int> = FinanceReportEngine.currentYearMonth(),
  val selectedYear: Int = FinanceReportEngine.currentYearMonth().first,
  val incomes: List<IncomeEntity> = emptyList(),
  val expenses: List<ExpenseEntity> = emptyList(),
  val customCategories: List<CustomCategoryEntity> = emptyList(),
  val allBudgets: List<MonthlyBudgetEntity> = emptyList(),
  val dailyReport: DailyFinancialReport? = null,
  val monthlyReport: MonthlyFinancialReport? = null,
  val yearlyReport: YearlyFinancialReport? = null,
  val budgetAlerts: List<BudgetStatusItem> = emptyList(),
  val monthlyAiAnalysisText: String = "",
  val isMonthlyAiLoading: Boolean = false,
  val dailyAiInsightText: String = "",
  val isDailyAiLoading: Boolean = false,
)

private data class FinanceBaseBundle(
  val settings: UserSettings,
  val incomes: List<IncomeEntity>,
  val expenses: List<ExpenseEntity>,
  val savings: List<TransactionEntity>,
  val customCategories: List<CustomCategoryEntity>,
  val budgets: List<MonthlyBudgetEntity>,
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = (application as SavingsApp).repository
  private val appContext = application.applicationContext

  private val _selectedDateKey = MutableStateFlow(SmartSavingsEngine.todayDateKey())
  private val _selectedMonthYear = MutableStateFlow(FinanceReportEngine.currentYearMonth())
  private val _selectedYear = MutableStateFlow(FinanceReportEngine.currentYearMonth().first)

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 6)
  val events = _events.asSharedFlow()

  private val _monthlyAiAnalysis = MutableStateFlow("")
  val monthlyAiAnalysis: StateFlow<String> = _monthlyAiAnalysis

  private val _isMonthlyAiLoading = MutableStateFlow(false)
  val isMonthlyAiLoading: StateFlow<Boolean> = _isMonthlyAiLoading

  private val _dailyAiInsight = MutableStateFlow("")
  val dailyAiInsight: StateFlow<String> = _dailyAiInsight

  private val _isDailyAiLoading = MutableStateFlow(false)
  val isDailyAiLoading: StateFlow<Boolean> = _isDailyAiLoading

  private val baseFlow =
    combine(
      combine(
        repository.settingsFlow,
        repository.incomesFlow,
        repository.expensesFlow,
      ) { settings, incomes, expenses -> Triple(settings, incomes, expenses) },
      combine(
        repository.transactionsFlow,
        repository.customCategoriesFlow,
        repository.budgetsFlow,
      ) { savings, cats, budgets -> Triple(savings, cats, budgets) },
    ) { first, second ->
      FinanceBaseBundle(
        settings = first.first,
        incomes = first.second,
        expenses = first.third,
        savings = second.first,
        customCategories = second.second,
        budgets = second.third,
      )
    }

  val uiState: StateFlow<FinanceUiState> =
    combine(
      baseFlow,
      _selectedDateKey,
      _selectedMonthYear,
      _selectedYear,
    ) { base, selDate, selYM, selYear ->
      val lang = base.settings.language
      val todayKey = SmartSavingsEngine.todayDateKey()
      val availableNow =
        FinanceReportEngine.calculateAvailableBalance(
          openingBalance = base.settings.openingBalance,
          incomes = base.incomes,
          expenses = base.expenses,
          confirmedSavings = base.savings,
        )
      val todayInc = base.incomes.filter { !it.isDeleted && it.dateKey == todayKey }.sumOf { it.amount }
      val todayExp = base.expenses.filter { !it.isDeleted && it.dateKey == todayKey }.sumOf { it.amount }
      val todaySav = base.savings.filter { !it.isDeleted && it.dateKey == todayKey }.sumOf { it.amount }

      val daily =
        FinanceReportEngine.buildDailyReport(
          dateKey = selDate,
          openingBalance = base.settings.openingBalance,
          incomes = base.incomes,
          expenses = base.expenses,
          confirmedSavings = base.savings,
          customCategories = base.customCategories,
          language = lang,
        )
      val monthly =
        FinanceReportEngine.buildMonthlyReport(
          year = selYM.first,
          month1Based = selYM.second,
          openingBalance = base.settings.openingBalance,
          incomes = base.incomes,
          expenses = base.expenses,
          confirmedSavings = base.savings,
          budgets = base.budgets,
          customCategories = base.customCategories,
          language = lang,
        )
      val yearly =
        FinanceReportEngine.buildYearlyReport(
          year = selYear,
          incomes = base.incomes,
          expenses = base.expenses,
          confirmedSavings = base.savings,
          customCategories = base.customCategories,
          language = lang,
        )
      val alerts = monthly.budgetItems.filter { it.isApproaching || it.isExceeded }

      FinanceUiState(
        isLoaded = true,
        openingBalance = base.settings.openingBalance,
        availableBalanceNow = availableNow,
        todayIncome = todayInc,
        todayExpense = todayExp,
        todaySavings = todaySav,
        selectedDateKey = selDate,
        selectedMonthYear = selYM,
        selectedYear = selYear,
        incomes = base.incomes,
        expenses = base.expenses,
        customCategories = base.customCategories,
        allBudgets = base.budgets,
        dailyReport = daily,
        monthlyReport = monthly,
        yearlyReport = yearly,
        budgetAlerts = alerts,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceUiState(),
      )

  fun setSelectedDate(dateKey: String) {
    _selectedDateKey.value = dateKey
    _dailyAiInsight.value = ""
  }

  fun shiftSelectedDate(deltaDays: Int) {
    _selectedDateKey.value = FinanceReportEngine.shiftDateKey(_selectedDateKey.value, deltaDays)
    _dailyAiInsight.value = ""
  }

  fun shiftSelectedMonth(deltaMonths: Int) {
    val cur = _selectedMonthYear.value
    _selectedMonthYear.value = FinanceReportEngine.shiftYearMonth(cur.first, cur.second, deltaMonths)
    _monthlyAiAnalysis.value = ""
  }

  fun setSelectedMonthYear(year: Int, month: Int) {
    _selectedMonthYear.value = year to month.coerceIn(1, 12)
    _monthlyAiAnalysis.value = ""
  }

  fun shiftSelectedYear(deltaYears: Int) {
    _selectedYear.value = (_selectedYear.value + deltaYears).coerceIn(2020, 2040)
  }

  fun setMonthlyAiResult(text: String, loading: Boolean) {
    _monthlyAiAnalysis.value = text
    _isMonthlyAiLoading.value = loading
  }

  fun setDailyAiResult(text: String, loading: Boolean) {
    _dailyAiInsight.value = text
    _isDailyAiLoading.value = loading
  }

  fun addIncome(
    amount: Int,
    categoryId: String,
    dateKey: String,
    note: String,
    language: AppLanguage,
  ) {
    viewModelScope.launch {
      repository.addIncome(amount, categoryId, dateKey, note)
      _events.tryEmit(
        if (language == AppLanguage.BN) "✅ ৳$amount আয় যোগ করা হয়েছে"
        else "✅ ৳$amount income recorded"
      )
    }
  }

  fun updateIncome(
    id: Long,
    amount: Int,
    categoryId: String,
    dateKey: String,
    note: String,
    language: AppLanguage,
  ) {
    viewModelScope.launch {
      repository.updateIncome(id, amount, categoryId, dateKey, note)
      _events.tryEmit(if (language == AppLanguage.BN) "আয়ের তথ্য আপডেট হয়েছে" else "Income updated")
    }
  }

  fun deleteIncome(id: Long, language: AppLanguage) {
    viewModelScope.launch {
      repository.deleteIncome(id)
      _events.tryEmit(if (language == AppLanguage.BN) "আয়ের রেকর্ড মুছে ফেলা হয়েছে" else "Income deleted")
    }
  }

  fun addExpense(
    amount: Int,
    categoryId: String,
    paymentMethodId: String,
    dateKey: String,
    note: String,
    language: AppLanguage,
  ) {
    viewModelScope.launch {
      repository.addExpense(amount, categoryId, paymentMethodId, dateKey, note)
      val monthKey = dateKey.take(7)
      val allExp = repository.getExpensesOnce()
      val monthExp = allExp.filter { !it.isDeleted && it.dateKey.startsWith(monthKey) }
      val allBudgets = uiState.value.allBudgets
      val cats = repository.getCustomCategoriesOnce()
      val match =
        FinanceReportEngine.buildBudgetStatusList(monthKey, monthExp, allBudgets, cats, language)
          .firstOrNull { it.categoryId == categoryId }

      if (match != null && match.isExceeded) {
        val alertMsg =
          if (language == AppLanguage.BN) {
            "⚠️ সতর্কতা: ${match.label} বাজেট অতিক্রম করেছে! (৳${match.spentAmount} / ৳${match.limitAmount})"
          } else {
            "⚠️ Alert: ${match.label} budget exceeded! (৳${match.spentAmount} / ৳${match.limitAmount})"
          }
        _events.tryEmit(alertMsg)
        NotificationHelper.showBudgetAlertNotification(appContext, match.label, alertMsg)
      } else if (match != null && match.isApproaching) {
        val warnMsg =
          if (language == AppLanguage.BN) {
            "⚠️ ${match.label} বাজেটের ${match.usagePercent}% ব্যবহৃত হয়েছে (৳${match.spentAmount}/৳${match.limitAmount})"
          } else {
            "⚠️ ${match.label} budget is ${match.usagePercent}% used (৳${match.spentAmount}/৳${match.limitAmount})"
          }
        _events.tryEmit(warnMsg)
      } else {
        _events.tryEmit(
          if (language == AppLanguage.BN) "✅ ৳$amount খরচ সংরক্ষিত হয়েছে"
          else "✅ ৳$amount expense recorded"
        )
      }
    }
  }

  fun updateExpense(
    id: Long,
    amount: Int,
    categoryId: String,
    paymentMethodId: String,
    dateKey: String,
    note: String,
    language: AppLanguage,
  ) {
    viewModelScope.launch {
      repository.updateExpense(id, amount, categoryId, paymentMethodId, dateKey, note)
      _events.tryEmit(if (language == AppLanguage.BN) "খরচের তথ্য আপডেট হয়েছে" else "Expense updated")
    }
  }

  fun deleteExpense(id: Long, language: AppLanguage) {
    viewModelScope.launch {
      repository.deleteExpense(id)
      _events.tryEmit(if (language == AppLanguage.BN) "খরচের রেকর্ড মুছে ফেলা হয়েছে" else "Expense deleted")
    }
  }

  fun addCustomCategory(type: String, name: String, language: AppLanguage) {
    viewModelScope.launch {
      if (name.trim().isEmpty()) return@launch
      repository.addCustomCategory(type, name.trim())
      _events.tryEmit(
        if (language == AppLanguage.BN) "✅ নতুন ক্যাটাগরি \"${name.trim()}\" যোগ হয়েছে"
        else "✅ Category \"${name.trim()}\" added"
      )
    }
  }

  fun deleteCustomCategory(id: Long) {
    viewModelScope.launch { repository.deleteCustomCategory(id) }
  }

  fun saveBudgetLimit(
    monthKey: String,
    categoryId: String,
    limitAmount: Int,
    language: AppLanguage,
  ) {
    viewModelScope.launch {
      repository.setMonthlyBudget(monthKey, categoryId, limitAmount)
      _events.tryEmit(
        if (language == AppLanguage.BN) {
          if (limitAmount > 0) "✅ মাসিক বাজেট ৳$limitAmount সেভ হয়েছে" else "বাজেট সীমা সরানো হয়েছে"
        } else {
          if (limitAmount > 0) "✅ Monthly budget ৳$limitAmount saved" else "Budget limit removed"
        }
      )
    }
  }

  fun setOpeningBalance(amount: Int, language: AppLanguage) {
    viewModelScope.launch {
      repository.setOpeningBalance(amount.coerceAtLeast(0))
      _events.tryEmit(
        if (language == AppLanguage.BN) "✅ শুরুর ব্যালেন্স ৳${amount.coerceAtLeast(0)} আপডেট হয়েছে"
        else "✅ Opening balance updated to ৳${amount.coerceAtLeast(0)}"
      )
    }
  }

  fun updateDailyReportNotification(enabled: Boolean, hour: Int, minute: Int, language: AppLanguage) {
    viewModelScope.launch {
      repository.setDailyReportNotificationSettings(enabled, hour, minute)
      NotificationHelper.scheduleDailyReport(appContext, enabled, hour, minute)
      _events.tryEmit(
        if (language == AppLanguage.BN) "✅ দৈনিক AI রিপোর্ট নোটিফিকেশন সেট হয়েছে"
        else "✅ Daily AI report notification saved"
      )
    }
  }

  fun sendTestDailyReportNotification(language: AppLanguage) {
    viewModelScope.launch {
      val settings = repository.getSettingsOnce()
      val report =
        FinanceReportEngine.buildDailyReport(
          dateKey = SmartSavingsEngine.todayDateKey(),
          openingBalance = settings.openingBalance,
          incomes = repository.getIncomesOnce(),
          expenses = repository.getExpensesOnce(),
          confirmedSavings = repository.getTransactionsOnce(),
          customCategories = repository.getCustomCategoriesOnce(),
          language = AppLanguage.BN,
        )
      val body = FinanceReportEngine.formatDailyReportNotificationBn(report)
      val sent = NotificationHelper.showDailyReportNotification(appContext, body, bypassDuplicateCheck = true)
      _events.tryEmit(
        if (sent) {
          if (language == AppLanguage.BN) "টেস্ট দৈনিক রিপোর্ট পাঠানো হয়েছে!" else "Test daily report sent!"
        } else {
          if (language == AppLanguage.BN) "নোটিফিকেশন পারমিশন দেওয়া নেই!" else "Notification permission required!"
        }
      )
    }
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return FinanceViewModel(application) as T
    }
  }
}
