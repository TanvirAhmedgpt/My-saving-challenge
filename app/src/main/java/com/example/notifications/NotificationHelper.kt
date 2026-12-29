package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.cloud.DeveloperConstants
import com.example.domain.SmartSavingsEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Calendar

object NotificationHelper {
  const val CHANNEL_ID = "savings_daily_reminder"
  private const val NOTIFICATION_ID = 36501
  private const val ALARM_REQUEST_CODE = 36502
  private const val REPORT_NOTIFICATION_ID = 36503
  private const val REPORT_ALARM_REQUEST_CODE = 36504
  private const val BUDGET_ALERT_NOTIFICATION_ID = 36505
  private const val PREF_NAME = "reminder_guard_prefs"
  private const val KEY_LAST_NOTIFIED_DATE = "last_notified_date"
  private const val KEY_LAST_REPORT_DATE = "last_report_date"

  const val DEFAULT_MORNING_HOUR = 8
  const val DEFAULT_MORNING_MINUTE = 30
  const val DEFAULT_DAILY_REMINDER_HOUR = 19
  const val DEFAULT_DAILY_REMINDER_MINUTE = 30
  const val DEFAULT_DAILY_REPORT_HOUR = 21
  const val DEFAULT_DAILY_REPORT_MINUTE = 0

  fun isVerifiedDeveloperUser(): Boolean =
    runCatching {
      Firebase.auth.currentUser?.email?.equals(
        DeveloperConstants.DEVELOPER_ADMIN_EMAIL,
        ignoreCase = true,
      ) == true
    }.getOrDefault(false)

  fun senderTitleBn(isDeveloper: Boolean = isVerifiedDeveloperUser()): String =
    if (isDeveloper) "আমার সঞ্চয় বন্ধু"
    else "${DeveloperConstants.DEVELOPER_NAME_BN} • AI মেন্টর"

  /**
   * Automatically schedules the full suite of AI-managed notifications so users never have
   * to manually configure reminder times or toggle individual switches.
   */
  fun ensureAllAutoNotificationsScheduled(context: Context) {
    val appCtx = context.applicationContext
    createNotificationChannel(appCtx)
    scheduleMorningCheckIn(
      context = appCtx,
      enabled = true,
      hour = DEFAULT_MORNING_HOUR,
      minute = DEFAULT_MORNING_MINUTE,
    )
    scheduleDailyReminder(
      context = appCtx,
      enabled = true,
      hour = DEFAULT_DAILY_REMINDER_HOUR,
      minute = DEFAULT_DAILY_REMINDER_MINUTE,
    )
    scheduleDailyReport(
      context = appCtx,
      enabled = true,
      hour = DEFAULT_DAILY_REPORT_HOUR,
      minute = DEFAULT_DAILY_REPORT_MINUTE,
    )
    scheduleWeeklyAndMonthlyReviews(
      context = appCtx,
      weeklyEnabled = true,
      monthlyEnabled = true,
    )
  }

  fun gentleFollowUpMessagesForRole(isDeveloper: Boolean = isVerifiedDeveloperUser()): List<String> =
    if (isDeveloper) {
      gentleFollowUpMessages
    } else {
      listOf(
        "আসসালামু আলাইকুম! আমি ${DeveloperConstants.DEVELOPER_NAME_BN} বলছি — কোনো সমস্যা হচ্ছে কি? আজকে সঞ্চয় করতে না পারলে একদম চাপ নেবেন না, চাইলে একটু কথা বললেই ভালো লাগবে।",
        "ব্যস্ত দিন যাচ্ছে নাকি? একটু সময় পেলে অ্যাপে এসে ঘুরে যান, না পারলেও কোনো টেনশন নেই — আমি আপনার পাশেই আছি।",
        "সব ঠিক আছে তো? আজ সঞ্চয় না করলেও সমস্যা নেই, নিজের খেয়াল রাখুন। আপনি চাইলে শুধু একটু আড্ডা দিলেই খুশি হব!",
      )
    }

  fun showAutoTestNotification(
    context: Context,
    isDeveloper: Boolean = isVerifiedDeveloperUser(),
  ): Boolean {
    val title = senderTitleBn(isDeveloper)
    val body =
      if (isDeveloper) {
        "স্যার, আপনার AI অটো নোটিফিকেশন সিস্টেম সম্পূর্ণ চালু আছে! কোনো সময় সিলেক্ট করার দরকার নেই — আমি নিজেই সময়মতো আপনাকে মনে করিয়ে দেব।"
      } else {
        "আসসালামু আলাইকুম! আমি ${DeveloperConstants.DEVELOPER_NAME_BN}। আপনার AI অটো নোটিফিকেশন চালু আছে — আলাদা করে সময় সেট করতে হবে না, আমি নিজেই সময়মতো খোঁজ ও রিপোর্ট পাঠাব।"
      }
    return showProactiveNotification(
      context = context,
      notificationId = FOLLOWUP_NOTIFICATION_ID,
      title = title,
      message = body,
      openAiCompanion = true,
    )
  }

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = context.getString(R.string.notification_channel_name)
      val descriptionText = context.getString(R.string.notification_channel_description)
      val importance = NotificationManager.IMPORTANCE_HIGH
      val channel =
        NotificationChannel(CHANNEL_ID, name, importance).apply {
          description = descriptionText
          enableVibration(true)
        }
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      notificationManager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun scheduleDailyReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, DailyReminderReceiver::class.java)
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    alarmManager.cancel(pendingIntent)
    if (!enabled) return

    val cal =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis() + 5000L) {
          add(Calendar.DAY_OF_YEAR, 1)
        }
      }

    // Battery-friendly inexact-or-exact alarm without requiring restricted SCHEDULE_EXACT_ALARM
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    } else {
      alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    }
  }

  fun showDailyReminderNotification(
    context: Context,
    title: String,
    message: String,
    bypassDuplicateCheck: Boolean = false,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false

    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    if (!bypassDuplicateCheck) {
      val lastDate = guardPrefs.getString(KEY_LAST_NOTIFIED_DATE, "")
      if (lastDate == todayKey) {
        return false
      }
    }

    createNotificationChannel(context)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_daily_assistant", true)
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        0,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    if (!bypassDuplicateCheck) {
      guardPrefs.edit().putString(KEY_LAST_NOTIFIED_DATE, todayKey).apply()
    }
    recordNotificationSent(context, title)
    return true
  }

  fun scheduleDailyReport(context: Context, enabled: Boolean, hour: Int, minute: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, DailyReportReceiver::class.java)
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        REPORT_ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    alarmManager.cancel(pendingIntent)
    if (!enabled) return

    val cal =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis() + 5000L) {
          add(Calendar.DAY_OF_YEAR, 1)
        }
      }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    } else {
      alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    }
  }

  fun showDailyReportNotification(
    context: Context,
    summaryMessage: String,
    bypassDuplicateCheck: Boolean = false,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    if (!bypassDuplicateCheck && guardPrefs.getString(KEY_LAST_REPORT_DATE, "") == todayKey) {
      return false
    }

    createNotificationChannel(context)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_daily_report", true)
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        1,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle("দৈনিক AI আর্থিক রিপোর্ট")
        .setContentText("আজকের আয়, খরচ ও সঞ্চয়ের হিসাব দেখুন")
        .setStyle(NotificationCompat.BigTextStyle().bigText(summaryMessage))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(REPORT_NOTIFICATION_ID, notification)
    if (!bypassDuplicateCheck) {
      guardPrefs.edit().putString(KEY_LAST_REPORT_DATE, todayKey).apply()
    }
    recordNotificationSent(context, "দৈনিক AI আর্থিক রিপোর্ট")
    return true
  }

  fun showBudgetAlertNotification(
    context: Context,
    categoryLabel: String,
    message: String,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    createNotificationChannel(context)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_daily_report", true)
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        2,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle("বাজেট সতর্কতা • $categoryLabel")
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(BUDGET_ALERT_NOTIFICATION_ID, notification)
    return true
  }

  private const val MORNING_ALARM_REQUEST_CODE = 36510
  private const val FOLLOWUP_ALARM_REQUEST_CODE = 36511
  private const val WEEKLY_ALARM_REQUEST_CODE = 36512
  private const val MONTHLY_ALARM_REQUEST_CODE = 36513
  private const val MORNING_NOTIFICATION_ID = 36520
  private const val FOLLOWUP_NOTIFICATION_ID = 36521
  private const val WEEKLY_NOTIFICATION_ID = 36522
  private const val MONTHLY_NOTIFICATION_ID = 36523
  private const val KEY_LAST_APP_OPEN_DATE = "last_app_open_date"
  private const val KEY_FOLLOWUP_COUNT_DATE = "followup_count_date"
  private const val KEY_FOLLOWUP_COUNT = "followup_count"
  private const val KEY_LAST_MORNING_DATE = "last_morning_date"
  const val MAX_DAILY_FOLLOWUPS = 3

  const val ACTION_MORNING = "com.example.notifications.ACTION_MORNING"
  const val ACTION_FOLLOWUP = "com.example.notifications.ACTION_FOLLOWUP"
  const val ACTION_WEEKLY = "com.example.notifications.ACTION_WEEKLY"
  const val ACTION_MONTHLY = "com.example.notifications.ACTION_MONTHLY"

  fun markAppOpenedToday(context: Context) {
    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    guardPrefs.edit().putString(KEY_LAST_APP_OPEN_DATE, todayKey).apply()
    cancelTodayFollowUps(context)
  }

  fun hasOpenedAppToday(context: Context): Boolean {
    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    return guardPrefs.getString(KEY_LAST_APP_OPEN_DATE, "") == todayKey
  }

  fun getFollowUpCountToday(context: Context): Int {
    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    return if (guardPrefs.getString(KEY_FOLLOWUP_COUNT_DATE, "") == todayKey) {
      guardPrefs.getInt(KEY_FOLLOWUP_COUNT, 0)
    } else {
      0
    }
  }

  fun incrementFollowUpCountToday(context: Context): Int {
    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val next = getFollowUpCountToday(context) + 1
    guardPrefs.edit()
      .putString(KEY_FOLLOWUP_COUNT_DATE, todayKey)
      .putInt(KEY_FOLLOWUP_COUNT, next)
      .apply()
    return next
  }

  fun markMorningShownToday(context: Context): Boolean {
    val todayKey = SmartSavingsEngine.todayDateKey()
    val guardPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    if (guardPrefs.getString(KEY_LAST_MORNING_DATE, "") == todayKey) return false
    guardPrefs.edit().putString(KEY_LAST_MORNING_DATE, todayKey).apply()
    return true
  }

  private fun scheduleAlarm(
    context: Context,
    action: String,
    requestCode: Int,
    triggerAtMillis: Long,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent =
      Intent(context, ProactiveCompanionReceiver::class.java).apply { this.action = action }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    alarmManager.cancel(pendingIntent)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    } else {
      alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }
  }

  private fun cancelAlarm(context: Context, action: String, requestCode: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent =
      Intent(context, ProactiveCompanionReceiver::class.java).apply { this.action = action }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    alarmManager.cancel(pendingIntent)
  }

  fun scheduleMorningCheckIn(context: Context, enabled: Boolean, hour: Int, minute: Int) {
    if (!enabled) {
      cancelAlarm(context, ACTION_MORNING, MORNING_ALARM_REQUEST_CODE)
      return
    }
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis() + 5000L) {
          add(Calendar.DAY_OF_YEAR, 1)
        }
      }
    scheduleAlarm(context, ACTION_MORNING, MORNING_ALARM_REQUEST_CODE, cal.timeInMillis)
  }

  fun scheduleFollowUpReminder(context: Context, delayMinutes: Int = 120) {
    val triggerAt = System.currentTimeMillis() + delayMinutes.coerceAtLeast(15) * 60_000L
    scheduleAlarm(context, ACTION_FOLLOWUP, FOLLOWUP_ALARM_REQUEST_CODE, triggerAt)
  }

  fun cancelTodayFollowUps(context: Context) {
    cancelAlarm(context, ACTION_FOLLOWUP, FOLLOWUP_ALARM_REQUEST_CODE)
  }

  fun scheduleWeeklyAndMonthlyReviews(
    context: Context,
    weeklyEnabled: Boolean,
    monthlyEnabled: Boolean,
  ) {
    if (!weeklyEnabled) {
      cancelAlarm(context, ACTION_WEEKLY, WEEKLY_ALARM_REQUEST_CODE)
    } else {
      val weeklyCal =
        Calendar.getInstance().apply {
          set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
          set(Calendar.HOUR_OF_DAY, 10)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
          if (timeInMillis <= System.currentTimeMillis() + 5000L) {
            add(Calendar.WEEK_OF_YEAR, 1)
          }
        }
      scheduleAlarm(context, ACTION_WEEKLY, WEEKLY_ALARM_REQUEST_CODE, weeklyCal.timeInMillis)
    }

    if (!monthlyEnabled) {
      cancelAlarm(context, ACTION_MONTHLY, MONTHLY_ALARM_REQUEST_CODE)
    } else {
      val monthlyCal =
        Calendar.getInstance().apply {
          set(Calendar.DAY_OF_MONTH, 1)
          set(Calendar.HOUR_OF_DAY, 9)
          set(Calendar.MINUTE, 30)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
          if (timeInMillis <= System.currentTimeMillis() + 5000L) {
            add(Calendar.MONTH, 1)
          }
        }
      scheduleAlarm(context, ACTION_MONTHLY, MONTHLY_ALARM_REQUEST_CODE, monthlyCal.timeInMillis)
    }
  }

  fun showProactiveNotification(
    context: Context,
    notificationId: Int,
    title: String,
    message: String,
    openAiCompanion: Boolean = true,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    createNotificationChannel(context)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_ai_companion", openAiCompanion)
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
    recordNotificationSent(context, title)
    return true
  }

  fun recordNotificationSent(context: Context, title: String) {
    val cloudPrefs = context.applicationContext.getSharedPreferences("cloud_profile_prefs", Context.MODE_PRIVATE)
    val prev = cloudPrefs.getLong("total_notifs_sent", 0L)
    cloudPrefs.edit()
      .putLong("total_notifs_sent", prev + 1L)
      .putString("last_notif_title", title.take(120))
      .putLong("last_notif_sent_ms", System.currentTimeMillis())
      .apply()
  }

  fun showMorningCheckInNotification(
    context: Context,
    message: String,
    isDeveloper: Boolean = isVerifiedDeveloperUser(),
  ): Boolean =
    showProactiveNotification(
      context = context,
      notificationId = MORNING_NOTIFICATION_ID,
      title = "${senderTitleBn(isDeveloper)} • সকালের শুভেচ্ছা",
      message = message,
      openAiCompanion = true,
    )

  fun showFollowUpNotification(
    context: Context,
    message: String,
    isDeveloper: Boolean = isVerifiedDeveloperUser(),
  ): Boolean =
    showProactiveNotification(
      context = context,
      notificationId = FOLLOWUP_NOTIFICATION_ID,
      title = "${senderTitleBn(isDeveloper)} • আপনার খোঁজ নিচ্ছি",
      message = message,
      openAiCompanion = true,
    )

  fun showWeeklyReviewNotification(
    context: Context,
    message: String,
    isDeveloper: Boolean = isVerifiedDeveloperUser(),
  ): Boolean =
    showProactiveNotification(
      context = context,
      notificationId = WEEKLY_NOTIFICATION_ID,
      title = "সাপ্তাহিক AI পর্যালোচনা • ${senderTitleBn(isDeveloper)}",
      message = message,
      openAiCompanion = true,
    )

  fun showMonthlyReviewNotification(
    context: Context,
    message: String,
    isDeveloper: Boolean = isVerifiedDeveloperUser(),
  ): Boolean =
    showProactiveNotification(
      context = context,
      notificationId = MONTHLY_NOTIFICATION_ID,
      title = "মাসিক AI পর্যালোচনা • ${senderTitleBn(isDeveloper)}",
      message = message,
      openAiCompanion = true,
    )

  fun showDeveloperCongratsNotification(
    context: Context,
    title: String,
    body: String,
  ): Boolean =
    showProactiveNotification(
      context = context,
      notificationId = 36529,
      title = title,
      message = body,
      openAiCompanion = true,
    )

  fun showDeveloperCustomNotification(
    context: Context,
    title: String,
    body: String,
  ): Boolean =
    showProactiveNotification(
      context = context,
      notificationId = 36530,
      title = title,
      message = body,
      openAiCompanion = true,
    )

  val gentleFollowUpMessages =
    listOf(
      "স্যার, কোনো সমস্যা হচ্ছে কিনা আমাকে জানান। প্রয়োজনে আজকে সঞ্চয় করতে হবে না — আমার সাথে একটু পরামর্শ করুন! এত চাপ নেওয়ার প্রয়োজন নেই।",
      "স্যার, আজকের দিনটা ব্যস্ত যাচ্ছে নাকি? একটু সময় পেলে আমাকে বলুন, না পারলে আজ সঞ্চয় না করলেও একদম ঠিক আছে।",
      "স্যার, সব ঠিক আছে তো? সঞ্চয় নিয়ে কোনো টেনশন নেবেন না — আপনি চাইলে শুধু একটু কথা বললেই ভালো লাগবে!",
    )
}
