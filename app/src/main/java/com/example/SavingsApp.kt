package com.example

import android.app.Application
import com.example.data.local.PreferencesManager
import com.example.data.local.SavingsDatabase
import com.example.data.repository.SavingsRepository
import com.example.notifications.NotificationHelper

class SavingsApp : Application() {
  lateinit var repository: SavingsRepository
    private set

  override fun onCreate() {
    super.onCreate()
    NotificationHelper.ensureAllAutoNotificationsScheduled(this)
    val db = SavingsDatabase.getInstance(this)
    val prefs = PreferencesManager(this)
    repository = SavingsRepository(db, db.savingsDao(), db.aiDao(), db.financeDao(), db.withdrawalDao(), prefs)
  }
}
