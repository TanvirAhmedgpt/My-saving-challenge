package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appCtx = context.applicationContext
        val isDeveloper = NotificationHelper.isVerifiedDeveloperUser()
        val db = com.example.data.local.SavingsDatabase.getInstance(appCtx)
        val todayKey = com.example.domain.SmartSavingsEngine.todayDateKey()
        val allTx = db.savingsDao().getAllTransactionsOnce()
        val todaySaved = allTx.filter { it.dateKey == todayKey }.sumOf { it.amount }
        val totalSaved = allTx.sumOf { it.amount }
        val reminderText =
          if (todaySaved > 0) {
            if (isDeveloper) {
              "দারুণ স্যার! আজ ইতিমধ্যে ৳$todaySaved জমা হয়েছে (মোট সঞ্চয় ৳$totalSaved)।"
            } else {
              "মাশাআল্লাহ! আজ ইতিমধ্যে ৳$todaySaved জমা হয়েছে। দারুণ ধারাবাহিকতা — এভাবেই এগিয়ে যান!"
            }
          } else {
            if (isDeveloper) {
              "স্যার, আজকের দিনটা প্রায় শেষ — আজ কত টাকা জমাতে পেরেছেন? একটু সময় করে AI বন্ধুকে জানান।"
            } else {
              "আসসালামু আলাইকুম! আমি মোহাম্মদ তানভীর আহমেদ — আজকে এখনো সঞ্চয় হয়নি, সুযোগ পেলে অল্প হলেও আজ জমা করুন!"
            }
          }
        NotificationHelper.showDailyReminderNotification(
          context = appCtx,
          title = NotificationHelper.senderTitleBn(isDeveloper),
          message = reminderText,
          bypassDuplicateCheck = false,
        )
        if (todaySaved == 0 && !NotificationHelper.hasOpenedAppToday(appCtx)) {
          NotificationHelper.scheduleFollowUpReminder(appCtx, delayMinutes = 120)
        }
        NotificationHelper.scheduleDailyReminder(
          context = appCtx,
          enabled = true,
          hour = NotificationHelper.DEFAULT_DAILY_REMINDER_HOUR,
          minute = NotificationHelper.DEFAULT_DAILY_REMINDER_MINUTE,
        )
      } finally {
        pendingResult.finish()
      }
    }
  }
}
