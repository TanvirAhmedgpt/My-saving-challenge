package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.PreferencesManager
import com.example.data.local.SavingsDatabase
import com.example.domain.AppLanguage
import com.example.domain.FinanceReportEngine
import com.example.domain.SmartSavingsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Generates and displays the real daily financial report summary notification at the user-selected time.
 */
class DailyReportReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = PreferencesManager(appContext)
        val settings = prefs.getSettingsOnce()
        val db = SavingsDatabase.getInstance(appContext)
        val report =
          FinanceReportEngine.buildDailyReport(
            dateKey = SmartSavingsEngine.todayDateKey(),
            openingBalance = settings.openingBalance,
            incomes = db.financeDao().getAllIncomesOnce(),
            expenses = db.financeDao().getAllExpensesOnce(),
            confirmedSavings = db.savingsDao().getAllTransactionsOnce(),
            customCategories = db.financeDao().getCustomCategoriesOnce(),
            language = AppLanguage.BN,
          )
        val summaryBn = FinanceReportEngine.formatDailyReportNotificationBn(report)
        NotificationHelper.showDailyReportNotification(appContext, summaryBn)
        // Schedule tomorrow's report automatically
        NotificationHelper.scheduleDailyReport(
          context = appContext,
          enabled = true,
          hour = NotificationHelper.DEFAULT_DAILY_REPORT_HOUR,
          minute = NotificationHelper.DEFAULT_DAILY_REPORT_MINUTE,
        )
      } finally {
        pendingResult.finish()
      }
    }
  }
}
