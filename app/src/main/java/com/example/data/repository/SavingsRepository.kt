package com.example.data.repository

import androidx.room.withTransaction
import com.example.ai.AiMemoryCategory
import com.example.data.local.AiDao
import com.example.data.local.AiMemoryEntity
import com.example.data.local.AiMessageEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.ChallengeNumberEntity
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FinanceDao
import com.example.data.local.IncomeEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SavingsDao
import com.example.data.local.SavingsDatabase
import com.example.data.local.TransactionEntity
import com.example.data.local.WithdrawalDao
import com.example.data.local.WithdrawalEntity
import com.example.domain.AppLanguage
import com.example.domain.ChallengeStatus
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.domain.TransactionStatus
import com.example.domain.UserSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class SavingsRepository(
  private val database: SavingsDatabase,
  private val dao: SavingsDao,
  private val aiDao: AiDao,
  private val financeDao: FinanceDao,
  private val withdrawalDao: WithdrawalDao,
  private val prefs: PreferencesManager,
) {
  val settingsFlow: Flow<UserSettings> = prefs.settingsFlow
  val challengesFlow: Flow<List<ChallengeEntity>> = dao.observeChallenges()
  val transactionsFlow: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
  val challengeNumbersFlow: Flow<List<ChallengeNumberEntity>> = dao.observeAllChallengeNumbers()
  val aiMessagesFlow: Flow<List<AiMessageEntity>> = aiDao.observeMessages()
  val aiMemoriesFlow: Flow<List<AiMemoryEntity>> = aiDao.observeMemories()
  val incomesFlow: Flow<List<IncomeEntity>> = financeDao.observeAllIncomes()
  val expensesFlow: Flow<List<ExpenseEntity>> = financeDao.observeAllExpenses()
  val customCategoriesFlow: Flow<List<CustomCategoryEntity>> = financeDao.observeCustomCategories()
  val budgetsFlow: Flow<List<MonthlyBudgetEntity>> = financeDao.observeAllBudgets()
  val withdrawalsFlow: Flow<List<WithdrawalEntity>> = withdrawalDao.observeAllWithdrawals()

  suspend fun ensureDefaultChallengeIfNeeded() {
    val existing = dao.getChallengesOnce()
    if (existing.isEmpty()) {
      val id =
        dao.insertChallenge(
          ChallengeEntity(
            title = "৩৬৫ দিনের সঞ্চয় চ্যালেঞ্জ",
            methodId = SavingsMethod.CHALLENGE_365.id,
            targetAmount = SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL,
            targetDays = 365,
            statusId = ChallengeStatus.ACTIVE.id,
          )
        )
      prefs.setActiveChallengeId(id)
    }
  }

  suspend fun completeOnboarding(
    goalTitle: String,
    targetAmount: Int,
    targetDays: Int,
    reminderHour: Int,
    reminderMinute: Int,
    method: SavingsMethod,
  ) {
    database.withTransaction {
      val existing = dao.getChallengesOnce()
      val finalTarget =
        if (method == SavingsMethod.CHALLENGE_365 && targetAmount <= 0) {
          SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
        } else {
          targetAmount.coerceAtLeast(100)
        }
      val finalDays =
        if (method == SavingsMethod.CHALLENGE_365) 365 else targetDays.coerceAtLeast(1)
      val finalTitle =
        goalTitle.trim().ifEmpty {
          if (method == SavingsMethod.CHALLENGE_365) "৩৬৫ দিনের সঞ্চয় চ্যালেঞ্জ" else "ব্যক্তিগত সঞ্চয় লক্ষ্য"
        }

      val challengeId =
        if (existing.isEmpty()) {
          dao.insertChallenge(
            ChallengeEntity(
              title = finalTitle,
              methodId = method.id,
              targetAmount = finalTarget,
              targetDays = finalDays,
              statusId = ChallengeStatus.ACTIVE.id,
            )
          )
        } else {
          val first = existing.first()
          dao.updateChallenge(
            first.copy(
              title = finalTitle,
              methodId = method.id,
              targetAmount = finalTarget,
              targetDays = finalDays,
              updatedAt = System.currentTimeMillis(),
            )
          )
          first.id
        }

      prefs.setActiveChallengeId(challengeId)
    }

    val current = prefs.getSettingsOnce()
    prefs.setNotificationSettings(
      enabled = current.notificationsEnabled,
      hour = reminderHour,
      minute = reminderMinute,
      message = current.customReminderMessage,
    )
    prefs.setOnboardingCompleted(true)
  }

  suspend fun addChallenge(
    title: String,
    method: SavingsMethod,
    targetAmount: Int,
    targetDays: Int,
  ): Long {
    val cleanTarget =
      if (method == SavingsMethod.CHALLENGE_365) SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
      else targetAmount.coerceAtLeast(100)
    val cleanDays = if (method == SavingsMethod.CHALLENGE_365) 365 else targetDays.coerceAtLeast(1)
    val id =
      dao.insertChallenge(
        ChallengeEntity(
          title = title.trim().ifEmpty { "নতুন সেভিংস চ্যালেঞ্জ" },
          methodId = method.id,
          targetAmount = cleanTarget,
          targetDays = cleanDays,
          statusId = ChallengeStatus.ACTIVE.id,
        )
      )
    prefs.setActiveChallengeId(id)
    return id
  }

  suspend fun updateChallengeDetails(
    challengeId: Long,
    title: String,
    method: SavingsMethod,
    targetAmount: Int,
    targetDays: Int,
  ) {
    val existing = dao.getChallengeById(challengeId) ?: return
    dao.updateChallenge(
      existing.copy(
        title = title.trim().ifEmpty { existing.title },
        methodId = method.id,
        targetAmount = targetAmount.coerceAtLeast(100),
        targetDays = targetDays.coerceAtLeast(1),
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun togglePauseChallenge(challengeId: Long) {
    val existing = dao.getChallengeById(challengeId) ?: return
    val nextStatus =
      if (existing.statusId == ChallengeStatus.PAUSED.id) ChallengeStatus.ACTIVE.id
      else ChallengeStatus.PAUSED.id
    dao.updateChallenge(
      existing.copy(statusId = nextStatus, updatedAt = System.currentTimeMillis())
    )
  }

  suspend fun setActiveChallenge(challengeId: Long) {
    prefs.setActiveChallengeId(challengeId)
  }

  suspend fun resetChallenge(challengeId: Long) {
    database.withTransaction {
      dao.deleteTransactionsForChallenge(challengeId)
      dao.deleteChallengeNumbersForChallenge(challengeId)
      withdrawalDao.deleteWithdrawalsForChallenge(challengeId)
      val existing = dao.getChallengeById(challengeId)
      if (existing != null) {
        dao.updateChallenge(
          existing.copy(
            statusId = ChallengeStatus.ACTIVE.id,
            updatedAt = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  suspend fun logDailySavings(
    challengeId: Long,
    amount: Int,
    availableToday: Int,
    method: SavingsMethod,
    note: String,
    challengeDayNumber: Int? = null,
  ): Result<Long> {
    val todayKey = SmartSavingsEngine.todayDateKey()
    prefs.setTodayAvailable(todayKey, availableToday)

    if (amount <= 0) {
      return Result.success(0L)
    }

    return try {
      val txId =
        database.withTransaction {
          if (challengeDayNumber != null) {
            val already = dao.getChallengeNumber(challengeId, challengeDayNumber)
            if (already != null) {
              throw IllegalStateException("Number $challengeDayNumber already completed")
            }
          }
          val insertedId =
            dao.insertTransaction(
              TransactionEntity(
                challengeId = challengeId,
                amount = amount,
                availableAmountAtSave = availableToday,
                methodId = method.id,
                note = note.trim(),
                statusId = TransactionStatus.COMPLETED.id,
                challengeDayNumber = challengeDayNumber,
                dateKey = todayKey,
              )
            )
          if (challengeDayNumber != null) {
            dao.insertChallengeNumber(
              ChallengeNumberEntity(
                challengeId = challengeId,
                dayNumber = challengeDayNumber,
                transactionId = insertedId,
              )
            )
          }
          refreshChallengeCompletionStatus(challengeId)
          insertedId
        }
      Result.success(txId)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun complete365DayNumber(challengeId: Long, dayNumber: Int): Result<Long> {
    if (dayNumber !in 1..365) {
      return Result.failure(IllegalArgumentException("Day number must be 1..365"))
    }
    val todayKey = SmartSavingsEngine.todayDateKey()
    val settings = prefs.getSettingsOnce()
    val available =
      if (settings.todayAvailableDate == todayKey) settings.todayAvailableAmount else dayNumber

    return logDailySavings(
      challengeId = challengeId,
      amount = dayNumber,
      availableToday = available,
      method = SavingsMethod.CHALLENGE_365,
      note = "৩৬৫ চ্যালেঞ্জ বক্স #$dayNumber",
      challengeDayNumber = dayNumber,
    )
  }

  suspend fun updateTransaction(transactionId: Long, newAmount: Int, newNote: String) {
    if (newAmount <= 0) return
    database.withTransaction {
      val existing = dao.getTransactionById(transactionId) ?: return@withTransaction
      dao.updateTransaction(
        existing.copy(
          amount = newAmount,
          note = newNote.trim(),
          statusId = TransactionStatus.EDITED.id,
          updatedAt = System.currentTimeMillis(),
        )
      )
      refreshChallengeCompletionStatus(existing.challengeId)
    }
  }

  suspend fun deleteTransaction(transactionId: Long) {
    database.withTransaction {
      val existing = dao.getTransactionById(transactionId) ?: return@withTransaction
      dao.softDeleteTransaction(transactionId)
      dao.deleteChallengeNumberByTransaction(transactionId)
      refreshChallengeCompletionStatus(existing.challengeId)
    }
  }

  private suspend fun refreshChallengeCompletionStatus(challengeId: Long) {
    val challenge = dao.getChallengeById(challengeId) ?: return
    val txSum =
      dao.getAllTransactionsOnce().filter { it.challengeId == challengeId }.sumOf { it.amount }
    val withdrawalSum =
      withdrawalDao.getAllWithdrawalsOnce().filter { it.challengeId == challengeId }.sumOf { it.amount }
    val netSaved = (txSum - withdrawalSum).coerceAtLeast(0)
    val newStatus =
      when {
        netSaved >= challenge.targetAmount -> ChallengeStatus.COMPLETED.id
        challenge.statusId == ChallengeStatus.COMPLETED.id -> ChallengeStatus.ACTIVE.id
        else -> challenge.statusId
      }
    if (newStatus != challenge.statusId) {
      dao.updateChallenge(
        challenge.copy(statusId = newStatus, updatedAt = System.currentTimeMillis())
      )
    }
  }

  suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)

  suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)

  suspend fun setNotificationSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    message: String,
  ) = prefs.setNotificationSettings(enabled, hour, minute, message)

  suspend fun setTodayAvailableAmount(amount: Int) {
    prefs.setTodayAvailable(SmartSavingsEngine.todayDateKey(), amount)
  }

  suspend fun setAiPersonalityId(personalityId: String) = prefs.setAiPersonalityId(personalityId)

  suspend fun setLastLowSavingsAskedDate(dateKey: String) =
    prefs.setLastLowSavingsAskedDate(dateKey)

  suspend fun addAiMessage(
    role: String,
    text: String,
    contextTag: String = "chat",
    isError: Boolean = false,
  ): Long =
    aiDao.insertMessage(
      AiMessageEntity(
        role = role,
        text = text.trim(),
        dateKey = SmartSavingsEngine.todayDateKey(),
        contextTag = contextTag,
        isError = isError,
      )
    )

  suspend fun clearAiMessages() = aiDao.clearMessages()

  suspend fun getAiMessagesOnce(): List<AiMessageEntity> = aiDao.getMessagesOnce()

  suspend fun getAiMemoriesOnce(): List<AiMemoryEntity> = aiDao.getMemoriesOnce()

  suspend fun addAiMemory(category: AiMemoryCategory, content: String): Long {
    val clean = content.trim()
    if (clean.isEmpty()) return 0L
    // Avoid exact duplicate memories
    val existing = aiDao.getMemoriesOnce()
    val dup =
      existing.firstOrNull {
        it.category == category.id && it.content.equals(clean, ignoreCase = true)
      }
    if (dup != null) return dup.id
    return aiDao.insertMemory(AiMemoryEntity(category = category.id, content = clean))
  }

  suspend fun updateAiMemory(memoryId: Long, category: AiMemoryCategory, content: String) {
    val existing = aiDao.getMemoriesOnce().firstOrNull { it.id == memoryId } ?: return
    val clean = content.trim()
    if (clean.isEmpty()) return
    aiDao.updateMemory(
      existing.copy(
        category = category.id,
        content = clean,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteAiMemory(memoryId: Long) = aiDao.deleteMemoryById(memoryId)

  suspend fun clearAiMemories() = aiDao.clearMemories()

  // --- Income, Expense, Custom Category & Budget Operations ---
  suspend fun addIncome(
    amount: Int,
    categoryId: String,
    dateKey: String,
    note: String,
    timestamp: Long = System.currentTimeMillis(),
  ): Long {
    if (amount <= 0) return 0L
    return financeDao.insertIncome(
      IncomeEntity(
        amount = amount,
        categoryId = categoryId,
        dateKey = dateKey,
        timestamp = timestamp,
        note = note.trim(),
      )
    )
  }

  suspend fun updateIncome(id: Long, amount: Int, categoryId: String, dateKey: String, note: String) {
    if (amount <= 0) return
    val existing = financeDao.getIncomeById(id) ?: return
    financeDao.updateIncome(
      existing.copy(
        amount = amount,
        categoryId = categoryId,
        dateKey = dateKey,
        note = note.trim(),
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteIncome(id: Long) = financeDao.softDeleteIncome(id)

  suspend fun addExpense(
    amount: Int,
    categoryId: String,
    paymentMethodId: String,
    dateKey: String,
    note: String,
    timestamp: Long = System.currentTimeMillis(),
  ): Long {
    if (amount <= 0) return 0L
    return financeDao.insertExpense(
      ExpenseEntity(
        amount = amount,
        categoryId = categoryId,
        paymentMethodId = paymentMethodId,
        dateKey = dateKey,
        timestamp = timestamp,
        note = note.trim(),
      )
    )
  }

  suspend fun updateExpense(
    id: Long,
    amount: Int,
    categoryId: String,
    paymentMethodId: String,
    dateKey: String,
    note: String,
  ) {
    if (amount <= 0) return
    val existing = financeDao.getExpenseById(id) ?: return
    financeDao.updateExpense(
      existing.copy(
        amount = amount,
        categoryId = categoryId,
        paymentMethodId = paymentMethodId,
        dateKey = dateKey,
        note = note.trim(),
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteExpense(id: Long) = financeDao.softDeleteExpense(id)

  suspend fun addCustomCategory(type: String, name: String): Long {
    val clean = name.trim()
    if (clean.isEmpty()) return 0L
    return financeDao.insertCustomCategory(CustomCategoryEntity(type = type, name = clean))
  }

  suspend fun deleteCustomCategory(id: Long) = financeDao.deleteCustomCategoryById(id)

  suspend fun setMonthlyBudget(monthKey: String, categoryId: String, limitAmount: Int) {
    if (limitAmount <= 0) {
      financeDao.deleteBudget(monthKey, categoryId)
    } else {
      financeDao.upsertBudget(
        MonthlyBudgetEntity(
          monthKey = monthKey,
          categoryId = categoryId,
          limitAmount = limitAmount,
        )
      )
    }
  }

  suspend fun deleteMonthlyBudget(monthKey: String, categoryId: String) {
    financeDao.deleteBudget(monthKey, categoryId)
  }

  suspend fun setOpeningBalance(amount: Int) = prefs.setOpeningBalance(amount)

  suspend fun setDailyReportNotificationSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
  ) = prefs.setDailyReportNotificationSettings(enabled, hour, minute)

  suspend fun getIncomesOnce(): List<IncomeEntity> = financeDao.getAllIncomesOnce()

  suspend fun getExpensesOnce(): List<ExpenseEntity> = financeDao.getAllExpensesOnce()

  suspend fun getTransactionsOnce(): List<TransactionEntity> = dao.getAllTransactionsOnce()

  suspend fun getCustomCategoriesOnce(): List<CustomCategoryEntity> =
    financeDao.getCustomCategoriesOnce()

  suspend fun getSettingsOnce(): UserSettings = prefs.getSettingsOnce()

  // --- Confirmed Savings Withdrawals ---
  suspend fun recordConfirmedWithdrawal(
    challengeId: Long,
    amount: Int,
    reason: String,
    classificationId: String,
    aiRecommendation: String,
    userConfirmationStatus: String,
  ): Result<Long> {
    if (amount <= 0) {
      return Result.failure(IllegalArgumentException("Withdrawal amount must be positive"))
    }
    return try {
      val id =
        database.withTransaction {
          val depositsSum =
            dao.getAllTransactionsOnce().filter { it.challengeId == challengeId }.sumOf { it.amount }
          val prevWithdrawSum =
            withdrawalDao.getAllWithdrawalsOnce().filter { it.challengeId == challengeId }.sumOf { it.amount }
          val balanceBefore = (depositsSum - prevWithdrawSum).coerceAtLeast(0)
          if (amount > balanceBefore) {
            throw IllegalStateException("Insufficient savings balance (available: ৳$balanceBefore)")
          }
          val balanceAfter = balanceBefore - amount
          val insertedId =
            withdrawalDao.insertWithdrawal(
              WithdrawalEntity(
                challengeId = challengeId,
                amount = amount,
                reason = reason.trim(),
                classificationId = classificationId,
                aiRecommendation = aiRecommendation.trim(),
                userConfirmationStatus = userConfirmationStatus,
                balanceBefore = balanceBefore,
                balanceAfter = balanceAfter,
                dateKey = SmartSavingsEngine.todayDateKey(),
              )
            )
          refreshChallengeCompletionStatus(challengeId)
          insertedId
        }
      Result.success(id)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteWithdrawal(withdrawalId: Long) {
    database.withTransaction {
      val match = withdrawalDao.getAllWithdrawalsOnce().firstOrNull { it.id == withdrawalId }
      withdrawalDao.softDeleteWithdrawal(withdrawalId)
      match?.let { refreshChallengeCompletionStatus(it.challengeId) }
    }
  }

  suspend fun setProactiveCompanionSettings(
    morningEnabled: Boolean,
    morningHour: Int,
    morningMinute: Int,
    gentleFollowUpEnabled: Boolean,
    weeklyReviewEnabled: Boolean,
    monthlyReviewEnabled: Boolean,
  ) =
    prefs.setProactiveCompanionSettings(
      morningEnabled,
      morningHour,
      morningMinute,
      gentleFollowUpEnabled,
      weeklyReviewEnabled,
      monthlyReviewEnabled,
    )

  suspend fun getWithdrawalsOnce(): List<WithdrawalEntity> = withdrawalDao.getAllWithdrawalsOnce()

  suspend fun exportCsvHistory(): String {
    val transactions = dao.getAllTransactionsOnce()
    val challenges = dao.getChallengesOnce().associateBy { it.id }
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val sb = StringBuilder()
    sb.appendLine("# My Savings Challenge - Mohammad Tanvir Ahmed")
    sb.appendLine("Date,Challenge,Method,Amount (BDT),Status,Note")
    for (tx in transactions) {
      val challengeTitle = challenges[tx.challengeId]?.title?.replace(",", " ") ?: "Savings"
      val safeNote = tx.note.replace(",", " ").replace("\n", " ")
      sb.appendLine(
        "${fmt.format(Date(tx.timestamp))},$challengeTitle,${tx.methodId},${tx.amount},${tx.statusId},$safeNote"
      )
    }
    return sb.toString()
  }

  suspend fun exportBackupJson(): String {
    val settings = prefs.getSettingsOnce()
    val challenges = dao.getChallengesOnce()
    val transactions = dao.getAllTransactionsOnce()
    val numbers = dao.getAllChallengeNumbersOnce()

    val root = JSONObject()
    root.put("schemaVersion", 4)
    root.put("app", "My Savings Challenge")
    root.put("owner", settings.userName)
    root.put("exportedAt", System.currentTimeMillis())

    val settingsObj = JSONObject()
    settingsObj.put("onboardingCompleted", settings.onboardingCompleted)
    settingsObj.put("language", settings.language.name)
    settingsObj.put("isDarkTheme", settings.isDarkTheme)
    settingsObj.put("notificationsEnabled", settings.notificationsEnabled)
    settingsObj.put("reminderHour", settings.reminderHour)
    settingsObj.put("reminderMinute", settings.reminderMinute)
    settingsObj.put("customReminderMessage", settings.customReminderMessage)
    settingsObj.put("activeChallengeId", settings.activeChallengeId)
    settingsObj.put("aiPersonalityId", settings.aiPersonalityId)
    settingsObj.put("openingBalance", settings.openingBalance)
    settingsObj.put("dailyReportEnabled", settings.dailyReportEnabled)
    settingsObj.put("dailyReportHour", settings.dailyReportHour)
    settingsObj.put("dailyReportMinute", settings.dailyReportMinute)
    settingsObj.put("proactiveMorningEnabled", settings.proactiveMorningEnabled)
    settingsObj.put("morningHour", settings.morningHour)
    settingsObj.put("morningMinute", settings.morningMinute)
    settingsObj.put("gentleFollowUpEnabled", settings.gentleFollowUpEnabled)
    settingsObj.put("weeklyReviewEnabled", settings.weeklyReviewEnabled)
    settingsObj.put("monthlyReviewEnabled", settings.monthlyReviewEnabled)
    root.put("settings", settingsObj)

    val challengesArr = JSONArray()
    for (c in challenges) {
      challengesArr.put(
        JSONObject().apply {
          put("id", c.id)
          put("syncId", c.syncId)
          put("title", c.title)
          put("methodId", c.methodId)
          put("targetAmount", c.targetAmount)
          put("targetDays", c.targetDays)
          put("statusId", c.statusId)
          put("createdAt", c.createdAt)
          put("updatedAt", c.updatedAt)
        }
      )
    }
    root.put("challenges", challengesArr)

    val txArr = JSONArray()
    for (t in transactions) {
      txArr.put(
        JSONObject().apply {
          put("id", t.id)
          put("syncId", t.syncId)
          put("challengeId", t.challengeId)
          put("amount", t.amount)
          put("availableAmountAtSave", t.availableAmountAtSave)
          put("methodId", t.methodId)
          put("note", t.note)
          put("statusId", t.statusId)
          if (t.challengeDayNumber != null) put("challengeDayNumber", t.challengeDayNumber)
          put("dateKey", t.dateKey)
          put("timestamp", t.timestamp)
          put("updatedAt", t.updatedAt)
        }
      )
    }
    root.put("transactions", txArr)

    val numArr = JSONArray()
    for (n in numbers) {
      numArr.put(
        JSONObject().apply {
          put("challengeId", n.challengeId)
          put("dayNumber", n.dayNumber)
          put("transactionId", n.transactionId)
          put("completedAt", n.completedAt)
          put("syncId", n.syncId)
        }
      )
    }
    root.put("challengeNumbers", numArr)

    val aiMemoriesArr = JSONArray()
    for (m in aiDao.getMemoriesOnce()) {
      aiMemoriesArr.put(
        JSONObject().apply {
          put("category", m.category)
          put("content", m.content)
          put("createdAt", m.createdAt)
          put("updatedAt", m.updatedAt)
        }
      )
    }
    root.put("aiMemories", aiMemoriesArr)

    val aiMessagesArr = JSONArray()
    for (msg in aiDao.getMessagesOnce()) {
      aiMessagesArr.put(
        JSONObject().apply {
          put("role", msg.role)
          put("text", msg.text)
          put("timestamp", msg.timestamp)
          put("dateKey", msg.dateKey)
          put("contextTag", msg.contextTag)
        }
      )
    }
    root.put("aiMessages", aiMessagesArr)

    val incomesArr = JSONArray()
    for (inc in financeDao.getAllIncomesOnce()) {
      incomesArr.put(
        JSONObject().apply {
          put("syncId", inc.syncId)
          put("amount", inc.amount)
          put("categoryId", inc.categoryId)
          put("dateKey", inc.dateKey)
          put("timestamp", inc.timestamp)
          put("note", inc.note)
        }
      )
    }
    root.put("incomes", incomesArr)

    val expensesArr = JSONArray()
    for (exp in financeDao.getAllExpensesOnce()) {
      expensesArr.put(
        JSONObject().apply {
          put("syncId", exp.syncId)
          put("amount", exp.amount)
          put("categoryId", exp.categoryId)
          put("paymentMethodId", exp.paymentMethodId)
          put("dateKey", exp.dateKey)
          put("timestamp", exp.timestamp)
          put("note", exp.note)
        }
      )
    }
    root.put("expenses", expensesArr)

    val customCatArr = JSONArray()
    for (c in financeDao.getCustomCategoriesOnce()) {
      customCatArr.put(
        JSONObject().apply {
          put("id", c.id)
          put("type", c.type)
          put("name", c.name)
          put("createdAt", c.createdAt)
        }
      )
    }
    root.put("customCategories", customCatArr)

    val budgetsArr = JSONArray()
    for (b in financeDao.getAllBudgetsOnce()) {
      budgetsArr.put(
        JSONObject().apply {
          put("monthKey", b.monthKey)
          put("categoryId", b.categoryId)
          put("limitAmount", b.limitAmount)
        }
      )
    }
    root.put("monthlyBudgets", budgetsArr)

    val withdrawalsArr = JSONArray()
    for (w in withdrawalDao.getAllWithdrawalsOnce()) {
      withdrawalsArr.put(
        JSONObject().apply {
          put("syncId", w.syncId)
          put("challengeId", w.challengeId)
          put("amount", w.amount)
          put("reason", w.reason)
          put("classificationId", w.classificationId)
          put("aiRecommendation", w.aiRecommendation)
          put("userConfirmationStatus", w.userConfirmationStatus)
          put("balanceBefore", w.balanceBefore)
          put("balanceAfter", w.balanceAfter)
          put("dateKey", w.dateKey)
          put("timestamp", w.timestamp)
        }
      )
    }
    root.put("withdrawals", withdrawalsArr)

    return root.toString(2)
  }

  suspend fun restoreBackupJson(jsonText: String): Result<Int> {
    return try {
      val root = JSONObject(jsonText)
      val challengesArr = root.optJSONArray("challenges") ?: JSONArray()
      val txArr = root.optJSONArray("transactions") ?: JSONArray()
      val numArr = root.optJSONArray("challengeNumbers") ?: JSONArray()

      if (challengesArr.length() == 0 && txArr.length() == 0) {
        return Result.failure(IllegalArgumentException("Invalid or empty backup file"))
      }

      database.withTransaction {
        dao.clearAllChallengeNumbers()
        dao.clearAllTransactions()
        dao.clearAllChallenges()

        for (i in 0 until challengesArr.length()) {
          val obj = challengesArr.getJSONObject(i)
          dao.insertChallenge(
            ChallengeEntity(
              id = obj.getLong("id"),
              syncId = obj.optString("syncId", ""),
              title = obj.getString("title"),
              methodId = obj.getString("methodId"),
              targetAmount = obj.getInt("targetAmount"),
              targetDays = obj.getInt("targetDays"),
              statusId = obj.optString("statusId", ChallengeStatus.ACTIVE.id),
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }

        for (i in 0 until txArr.length()) {
          val obj = txArr.getJSONObject(i)
          dao.insertTransaction(
            TransactionEntity(
              id = obj.getLong("id"),
              syncId = obj.optString("syncId", ""),
              challengeId = obj.getLong("challengeId"),
              amount = obj.getInt("amount"),
              availableAmountAtSave = obj.optInt("availableAmountAtSave", 0),
              methodId = obj.getString("methodId"),
              note = obj.optString("note", ""),
              statusId = obj.optString("statusId", TransactionStatus.COMPLETED.id),
              challengeDayNumber =
                if (obj.has("challengeDayNumber")) obj.getInt("challengeDayNumber") else null,
              dateKey = obj.getString("dateKey"),
              timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
              updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }

        for (i in 0 until numArr.length()) {
          val obj = numArr.getJSONObject(i)
          dao.insertChallengeNumber(
            ChallengeNumberEntity(
              challengeId = obj.getLong("challengeId"),
              dayNumber = obj.getInt("dayNumber"),
              transactionId = obj.getLong("transactionId"),
              completedAt = obj.optLong("completedAt", System.currentTimeMillis()),
              syncId = obj.optString("syncId", ""),
            )
          )
        }
      }

      val aiMemoriesArr = root.optJSONArray("aiMemories")
      if (aiMemoriesArr != null) {
        aiDao.clearMemories()
        for (i in 0 until aiMemoriesArr.length()) {
          val obj = aiMemoriesArr.getJSONObject(i)
          aiDao.insertMemory(
            AiMemoryEntity(
              category = obj.optString("category", AiMemoryCategory.CUSTOM.id),
              content = obj.getString("content"),
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val aiMessagesArr = root.optJSONArray("aiMessages")
      if (aiMessagesArr != null) {
        aiDao.clearMessages()
        for (i in 0 until aiMessagesArr.length()) {
          val obj = aiMessagesArr.getJSONObject(i)
          aiDao.insertMessage(
            AiMessageEntity(
              role = obj.getString("role"),
              text = obj.getString("text"),
              timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
              dateKey = obj.optString("dateKey", SmartSavingsEngine.todayDateKey()),
              contextTag = obj.optString("contextTag", "chat"),
            )
          )
        }
      }

      val incomesArr = root.optJSONArray("incomes")
      if (incomesArr != null) {
        financeDao.clearAllIncomes()
        for (i in 0 until incomesArr.length()) {
          val obj = incomesArr.getJSONObject(i)
          financeDao.insertIncome(
            IncomeEntity(
              syncId = obj.optString("syncId", ""),
              amount = obj.getInt("amount"),
              categoryId = obj.getString("categoryId"),
              dateKey = obj.getString("dateKey"),
              timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
              note = obj.optString("note", ""),
            )
          )
        }
      }

      val expensesArr = root.optJSONArray("expenses")
      if (expensesArr != null) {
        financeDao.clearAllExpenses()
        for (i in 0 until expensesArr.length()) {
          val obj = expensesArr.getJSONObject(i)
          financeDao.insertExpense(
            ExpenseEntity(
              syncId = obj.optString("syncId", ""),
              amount = obj.getInt("amount"),
              categoryId = obj.getString("categoryId"),
              paymentMethodId = obj.optString("paymentMethodId", "cash"),
              dateKey = obj.getString("dateKey"),
              timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
              note = obj.optString("note", ""),
            )
          )
        }
      }

      val customCatArr = root.optJSONArray("customCategories")
      if (customCatArr != null) {
        financeDao.clearAllCustomCategories()
        for (i in 0 until customCatArr.length()) {
          val obj = customCatArr.getJSONObject(i)
          financeDao.insertCustomCategory(
            CustomCategoryEntity(
              id = obj.optLong("id", 0L),
              type = obj.getString("type"),
              name = obj.getString("name"),
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val budgetsArr = root.optJSONArray("monthlyBudgets")
      if (budgetsArr != null) {
        financeDao.clearAllBudgets()
        for (i in 0 until budgetsArr.length()) {
          val obj = budgetsArr.getJSONObject(i)
          financeDao.upsertBudget(
            MonthlyBudgetEntity(
              monthKey = obj.getString("monthKey"),
              categoryId = obj.getString("categoryId"),
              limitAmount = obj.getInt("limitAmount"),
            )
          )
        }
      }

      val withdrawalsArr = root.optJSONArray("withdrawals")
      if (withdrawalsArr != null) {
        withdrawalDao.clearAllWithdrawals()
        for (i in 0 until withdrawalsArr.length()) {
          val obj = withdrawalsArr.getJSONObject(i)
          withdrawalDao.insertWithdrawal(
            WithdrawalEntity(
              syncId = obj.optString("syncId", ""),
              challengeId = obj.getLong("challengeId"),
              amount = obj.getInt("amount"),
              reason = obj.optString("reason", ""),
              classificationId = obj.optString("classificationId", "important_non_urgent"),
              aiRecommendation = obj.optString("aiRecommendation", ""),
              userConfirmationStatus = obj.optString("userConfirmationStatus", "confirmed"),
              balanceBefore = obj.optInt("balanceBefore", 0),
              balanceAfter = obj.optInt("balanceAfter", 0),
              dateKey = obj.optString("dateKey", SmartSavingsEngine.todayDateKey()),
              timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            )
          )
        }
      }

      val sObj = root.optJSONObject("settings")
      if (sObj != null) {
        val current = prefs.getSettingsOnce()
        prefs.restoreAllSettings(
          current.copy(
            onboardingCompleted = sObj.optBoolean("onboardingCompleted", true),
            language =
              if (sObj.optString("language") == AppLanguage.EN.name) AppLanguage.EN
              else AppLanguage.BN,
            isDarkTheme = sObj.optBoolean("isDarkTheme", true),
            notificationsEnabled = sObj.optBoolean("notificationsEnabled", true),
            reminderHour = sObj.optInt("reminderHour", 20),
            reminderMinute = sObj.optInt("reminderMinute", 0),
            customReminderMessage =
              sObj.optString("customReminderMessage", current.customReminderMessage),
            activeChallengeId = sObj.optLong("activeChallengeId", 1L),
            aiPersonalityId = sObj.optString("aiPersonalityId", current.aiPersonalityId),
            openingBalance = sObj.optInt("openingBalance", current.openingBalance),
            dailyReportEnabled = sObj.optBoolean("dailyReportEnabled", current.dailyReportEnabled),
            dailyReportHour = sObj.optInt("dailyReportHour", current.dailyReportHour),
            dailyReportMinute = sObj.optInt("dailyReportMinute", current.dailyReportMinute),
            proactiveMorningEnabled =
              sObj.optBoolean("proactiveMorningEnabled", current.proactiveMorningEnabled),
            morningHour = sObj.optInt("morningHour", current.morningHour),
            morningMinute = sObj.optInt("morningMinute", current.morningMinute),
            gentleFollowUpEnabled =
              sObj.optBoolean("gentleFollowUpEnabled", current.gentleFollowUpEnabled),
            weeklyReviewEnabled =
              sObj.optBoolean("weeklyReviewEnabled", current.weeklyReviewEnabled),
            monthlyReviewEnabled =
              sObj.optBoolean("monthlyReviewEnabled", current.monthlyReviewEnabled),
          )
        )
      }
      Result.success(txArr.length())
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
