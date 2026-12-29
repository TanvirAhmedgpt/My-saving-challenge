package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.PreferencesManager
import com.example.data.local.SavingsDatabase
import com.example.domain.SmartSavingsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ProactiveCompanionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appCtx = context.applicationContext
        val isDeveloper = NotificationHelper.isVerifiedDeveloperUser()
        val db = SavingsDatabase.getInstance(appCtx)
        val todayKey = SmartSavingsEngine.todayDateKey()
        val allTx = db.savingsDao().getAllTransactionsOnce()
        val todaySaved = allTx.filter { it.dateKey == todayKey }.sumOf { it.amount }

        when (action) {
          NotificationHelper.ACTION_MORNING -> {
            if (NotificationHelper.markMorningShownToday(appCtx)) {
              val msg =
                if (todaySaved > 0) {
                  if (isDeveloper) {
                    "আসসালামু আলাইকুম স্যার! দারুণ শুরু — আজ ইতিমধ্যে ৳$todaySaved জমা হয়েছে।"
                  } else {
                    "আসসালামু আলাইকুম! আমি মোহাম্মদ তানভীর আহমেদ — দারুণ শুরু, আজ ইতিমধ্যে ৳$todaySaved জমা হয়েছে!"
                  }
                } else {
                  if (isDeveloper) {
                    "আসসালামু আলাইকুম স্যার! আজকের সঞ্চয় শুরু করবেন?"
                  } else {
                    "আসসালামু আলাইকুম! নতুন একটি সুন্দর সকাল — আজ অল্প হলেও সঞ্চয় শুরু করবেন?"
                  }
                }
              NotificationHelper.showMorningCheckInNotification(appCtx, msg, isDeveloper)
              if (todaySaved == 0) {
                NotificationHelper.scheduleFollowUpReminder(appCtx, delayMinutes = 120)
              }
            }
            NotificationHelper.scheduleMorningCheckIn(
              context = appCtx,
              enabled = true,
              hour = NotificationHelper.DEFAULT_MORNING_HOUR,
              minute = NotificationHelper.DEFAULT_MORNING_MINUTE,
            )
          }

          NotificationHelper.ACTION_FOLLOWUP -> {
            // Stop gentle follow-ups immediately if user opened app today or already saved
            if (todaySaved > 0 || NotificationHelper.hasOpenedAppToday(appCtx)) {
              return@launch
            }
            val currentCount = NotificationHelper.getFollowUpCountToday(appCtx)
            if (currentCount < NotificationHelper.MAX_DAILY_FOLLOWUPS) {
              val sentIndex = NotificationHelper.incrementFollowUpCountToday(appCtx) - 1
              val messages = NotificationHelper.gentleFollowUpMessagesForRole(isDeveloper)
              val msg = messages[sentIndex.coerceIn(0, messages.lastIndex)]
              NotificationHelper.showFollowUpNotification(appCtx, msg, isDeveloper)
              if (sentIndex + 1 < NotificationHelper.MAX_DAILY_FOLLOWUPS) {
                NotificationHelper.scheduleFollowUpReminder(appCtx, delayMinutes = 120)
              }
            }
          }

          NotificationHelper.ACTION_WEEKLY -> {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val cal = java.util.Calendar.getInstance()
            val last7Keys =
              (0 until 7)
                .map {
                  val key = fmt.format(cal.time)
                  cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
                  key
                }
                .toSet()
            val weeklySaved = allTx.filter { it.dateKey in last7Keys }.sumOf { it.amount }
            val msg =
              if (isDeveloper) {
                "স্যার, গত ৭ দিনে আপনার মোট প্রকৃত সঞ্চয় ৳$weeklySaved। আজকে একটু সময় করে সপ্তাহের পরিকল্পনাটা দেখে নেবেন?"
              } else {
                "গত ৭ দিনে আপনার মোট সঞ্চয় ৳$weeklySaved! দারুণ চেষ্টা — চলুন এই সপ্তাহের হিসাবটা একটু দেখে নিই।"
              }
            NotificationHelper.showWeeklyReviewNotification(appCtx, msg, isDeveloper)
            NotificationHelper.scheduleWeeklyAndMonthlyReviews(
              context = appCtx,
              weeklyEnabled = true,
              monthlyEnabled = true,
            )
          }

          NotificationHelper.ACTION_MONTHLY -> {
            val withdrawals = db.withdrawalDao().getAllWithdrawalsOnce()
            val netTotal =
              (allTx.sumOf { it.amount } - withdrawals.sumOf { it.amount }).coerceAtLeast(0)
            val msg =
              if (isDeveloper) {
                "নতুন মাসের শুভেচ্ছা স্যার! আপনার বর্তমান নিট সঞ্চয় ৳$netTotal। চলুন গত মাসের হিসাব ও নতুন মাসের বাজেট দেখে নিই।"
              } else {
                "নতুন মাসের শুভেচ্ছা! আপনার বর্তমান নিট সঞ্চয় ৳$netTotal। নতুন লক্ষ্য নিয়ে দারুণ শুরু করুন!"
              }
            NotificationHelper.showMonthlyReviewNotification(appCtx, msg, isDeveloper)
            NotificationHelper.scheduleWeeklyAndMonthlyReviews(
              context = appCtx,
              weeklyEnabled = true,
              monthlyEnabled = true,
            )
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
