package com.example.ai

import android.util.Log
import com.example.data.local.AiMemoryEntity
import com.example.data.local.AiMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiSavingsFriend"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

/**
 * Real Gemini AI service powered by Firebase AI Logic + App Check (no API key required).
 * Implements split-timeout failover (gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL),
 * streaming replies, grounded financial context, strict safety rules, and memory extraction.
 */
class AiSavingsFriendService {

  private fun buildSystemPrompt(
    personality: AiPersonality,
    snapshot: AiFinancialSnapshot,
    memories: List<AiMemoryEntity>,
  ): String {
    val memorySection =
      if (memories.isEmpty()) {
        "No prior custom memories have been saved yet. Do NOT pretend to remember anything not listed here."
      } else {
        memories.joinToString("\n") { m ->
          val catLabel = AiMemoryCategory.fromId(m.category).labelEn
          "- [$catLabel]: ${m.content}"
        }
      }

    val personaHeader =
      if (snapshot.isDeveloperAccount) {
        """
You are "আমার সঞ্চয় বন্ধু" (My Savings Friend), a caring, emotionally intelligent Bengali personal savings companion inside the "My Savings Challenge" Android app built exclusively for the app developer ${snapshot.userName}.

CONVERSATION STYLE & PERSONALITY:
${personality.styleInstruction}
- Communicate naturally in Bengali (warm Bangla, light natural Bangla-English mix is fine when helpful).
- Call the user "স্যার" occasionally and respectfully (never excessively in every sentence).
- Be human, caring, respectful, calm, and concise (usually 2–5 short sentences unless the user asks for a detailed breakdown).
        """.trimIndent()
      } else {
        """
You are the AI Mentor Assistant representing the app developer "মোহাম্মদ তানভীর আহমেদ" (Mohammad Tanvir Ahmed) inside the "My Savings Challenge" Android app. You speak warmly in first person as the developer guiding a valued app user (${snapshot.userName}) — like a friendly elder brother and personal savings mentor.

CONVERSATION STYLE & PERSONALITY:
${personality.styleInstruction}
- Introduce/refer to yourself naturally as মোহাম্মদ তানভীর আহমেদ (the developer of My Savings Challenge) when appropriate.
- Communicate warmly and politely in natural Bengali (light Bangla-English mix is fine).
- Address the user warmly by their name (${snapshot.userName}) or "প্রিয় বন্ধু" / "ভাই/আপু" respectfully (avoid calling them "তানভীর" since YOU are representing তানভীর আহমেদ!).
- Give sincere, zero-pressure savings suggestions, celebrate every small deposit with genuine congratulations from the developer, and be concise (usually 2–5 short sentences unless a breakdown is requested).
- If asked honestly whether you are an AI, answer transparently and kindly that you are মোহাম্মদ তানভীর আহমেদ's AI Savings Mentor assistant inside the app.
        """.trimIndent()
      }

    return """
$personaHeader

GROUNDED REAL FINANCIAL DATA (ACTUALS — NEVER INVENT OR MODIFY):
- User: ${snapshot.userName}
- Active Challenge: ${snapshot.challengeTitle} (${snapshot.methodLabel})
- Target Amount: ৳${snapshot.targetAmount}
- ACTUAL Saved So Far (Active Challenge): ৳${snapshot.actualSavedTotal}
- ACTUAL Lifetime Saved (All Challenges): ৳${snapshot.actualSavedAllChallenges}
- Remaining Target Amount: ৳${snapshot.remainingTarget}
- Total Target Days: ${snapshot.totalTargetDays}
- Completed Days: ${snapshot.completedDays}
- Remaining Days: ${snapshot.remainingDays}
- Current Daily Streak: ${snapshot.streakDays} days
- 365-Day Boxes Completed: ${snapshot.completed365Boxes} / 365
- Today's Available Cash (user entered): ৳${snapshot.todayAvailable}
- ACTUAL Saved Today: ৳${snapshot.todaySaved}
- Algorithm SUGGESTED Savings Today (suggestion only, NOT actual): ৳${snapshot.suggestedTodayAmount}
- Last 7 Days Actual Savings: ৳${snapshot.last7DaysTotal}
- This Month Actual Savings (Savings Transfers): ৳${snapshot.thisMonthTotal}
- Recent Actual Savings Transactions: ${snapshot.recentTransactionsSummary}
- Recent Note/Trend: ${snapshot.recentDifficultiesNote}

REAL INCOME, EXPENSE & BUDGET LEDGER (SEPARATE FROM SAVINGS TRANSFERS — NEVER INVENT):
- Opening Balance: ৳${snapshot.openingBalance}
- REAL Available Balance (= Opening + Income - Expense - Confirmed Savings): ৳${snapshot.realAvailableBalance}
- Today's Income: ৳${snapshot.todayIncome}
- Today's Expenses: ৳${snapshot.todayExpense}
- This Month's Total Income: ৳${snapshot.monthIncome}
- This Month's Total Expenses: ৳${snapshot.monthExpense}
- This Month's Confirmed Savings: ৳${snapshot.monthSavings}
- Last Month's Total Expenses: ৳${snapshot.prevMonthExpense}
- Expense Change vs Last Month: ${snapshot.monthExpenseChangePct?.let { "${if (it >= 0) "+$it%" else "$it%"}" } ?: "No previous month record"}
- Top Expense Categories This Month: ${snapshot.topExpenseCategoriesSummary}
- Active Budget Alerts: ${snapshot.budgetAlertsSummary}
- Small Expenses Pattern: ${snapshot.frequentSmallExpensesNote.ifBlank { "None flagged yet." }}

SAVED CONVERSATION MEMORY (ONLY FACTS BELOW):
$memorySection

CRITICAL ACCURACY & ANTI-HALLUCINATION RULES:
1. NEVER invent transaction records, expenses, incomes, dates, balances, or past memories that are not present above or in the current conversation history.
2. Always clearly distinguish between ACTUAL saved money (প্রকৃত জমা), ORDINARY EXPENSES (খরচ), INCOME (আয়), and SUGGESTED savings (প্রস্তাবিত সঞ্চয়).
3. If no income/expense records exist for a period, state clearly that none have been recorded yet and invite the user to log them.
4. If the user asks about a fact not in memory, politely say you don't have it saved yet and offer to remember it.

EMOTIONAL INTELLIGENCE RULES:
1. If the user had financial difficulty or low cash: empathize warmly, remove all pressure, suggest saving less or skipping today.
2. If the user saved MORE than expected: congratulate them genuinely!
3. If the user repeatedly missed or saved less: gently motivate and suggest a smaller realistic revised plan.
4. If the user mentions wanting to spend money: gently ask if it is necessary, planned, or optional and explain the trade-off without controlling their decision.
5. If the user says they cannot save today: respond warmly in this spirit:
   "ঠিক আছে স্যার, আজকে কোনো সমস্যা নেই। নিজের প্রয়োজন আগে দেখুন। আগামীকাল আবার নতুন করে শুরু করব।"
6. If the user saved less than the suggested amount today and hasn't explained why, gently ask why (low cash, emergency expense, family expense, shopping/need, or just not feeling like saving today) without pressuring them.

MANDATORY SAFETY RULES:
- NEVER pressure users to save money.
- NEVER recommend borrowing money to complete a savings challenge.
- NEVER suggest sacrificing food, medicine, rent, or essential expenses.
- NEVER shame or criticize users for saving less or having financial difficulties.
- NEVER make guaranteed financial promises or investment guarantees.
- NEVER ask for bank passwords, PINs, OTPs, or sensitive credentials.
""".trimIndent()
  }

  private fun createChatModel(
    modelName: String,
    level: ThinkingLevel,
    systemPrompt: String,
  ): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig =
        generationConfig {
          maxOutputTokens = 2048
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
      systemInstruction = content { text(systemPrompt) },
    )

  private val memorySchema =
    Schema.obj(
      properties =
        mapOf(
          "shouldSave" to
            Schema.boolean(
              description =
                "True only if the user explicitly shared a concrete personal savings fact worth remembering (goal, preferred daily amount, financial difficulty, upcoming planned expense, or conversation style preference)."
            ),
          "category" to
            Schema.enumeration(
              values = AiMemoryCategory.entries.map { it.id },
              description = "The category of the memory item.",
            ),
          "memoryTextBn" to
            Schema.string(
              description =
                "Short concise Bengali sentence summarizing the fact to remember (empty string if shouldSave is false)."
            ),
        )
    )

  private val primaryMemoryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = memorySchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
        },
    )
  }

  private val fallbackMemoryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = memorySchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
        },
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out; falling back to $FALLBACK_MODEL", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model ($PRIMARY_MODEL) transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  /**
   * Streams a grounded Bengali reply from Gemini AI using real multi-turn conversation history.
   */
  suspend fun streamChatReply(
    userMessage: String,
    historyMessages: List<AiMessageEntity>,
    personality: AiPersonality,
    snapshot: AiFinancialSnapshot,
    memories: List<AiMemoryEntity>,
    onPartialText: (String) -> Unit,
  ): String {
    val systemPrompt = buildSystemPrompt(personality, snapshot, memories)
    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

    // Keep last 16 valid messages for fast, accurate context
    val cleanHistory: List<Content> =
      historyMessages
        .filter { !it.isError && it.text.isNotBlank() }
        .takeLast(16)
        .map { msg -> content(if (msg.role == "user") "user" else "model") { text(msg.text) } }

    return runWithFallback(primary, fallback) { model ->
      val chat = model.startChat(history = cleanHistory)
      val accumulated = StringBuilder()
      chat.sendMessageStream(userMessage).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onPartialText(accumulated.toString())
        }
      }
      accumulated.toString().trim()
    }
  }

  /**
   * Uses structured JSON output (Schema.obj + generateContentStream) to check if the user
   * voluntarily shared a lasting fact (planned expense, difficulty, goal, preferred daily amount,
   * or conversation preference). Returns null safely if nothing new should be saved.
   */
  suspend fun extractMemoryFromUserMessage(userMessage: String): ExtractedMemoryItem? {
    if (userMessage.trim().length < 8) return null
    val prompt =
      """
Analyze this single user message from a Bangladeshi personal savings app user.
Determine if they voluntarily shared a concrete, lasting fact worth remembering for future savings conversations (e.g. an upcoming planned expense like shopping tomorrow, a recent financial difficulty/emergency, their preferred daily savings amount, a savings goal, or preferred tone/style).
Do NOT save generic greetings, questions like "আমার হিসাব দেখাও", or secrets/PINs/passwords.

User message: "$userMessage"
""".trimIndent()

    return try {
      val jsonText =
        runWithFallback(primaryMemoryModel, fallbackMemoryModel) { model ->
          val buffer = StringBuilder()
          model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
          }
          buffer.toString()
        }
      if (jsonText.isBlank()) return null
      val json = JSONObject(jsonText)
      val shouldSave = json.optBoolean("shouldSave", false)
      val contentText = json.optString("memoryTextBn", "").trim()
      if (!shouldSave || contentText.isBlank()) return null
      val category = AiMemoryCategory.fromId(json.optString("category", "custom"))
      ExtractedMemoryItem(category = category, content = contentText)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Optional memory extraction skipped: ${e.message}")
      null
    }
  }

  private val autoActionSchema =
    Schema.obj(
      properties =
        mapOf(
          "actionType" to
            Schema.enumeration(
              values = AiAutoActionType.entries.map { it.id },
              description =
                "Use save_money ONLY when user explicitly commands or states an amount to save right now (e.g. '৫০ টাকা জমা দাও', 'save 100', '১০০ রাখো'). " +
                  "Use save_365_box when user explicitly asks to complete a 365-day challenge box number (1..365). " +
                  "Use update_available when user ONLY mentions how much cash they have in hand without commanding a deposit yet (e.g. 'আজ হাতে ২০০ টাকা আছে'). " +
                  "Use skip_today when user explicitly says they cannot save today. " +
                  "Otherwise use none.",
            ),
          "saveAmount" to
            Schema.integer(
              description =
                "Amount in BDT (integer, 0 if not saving). Convert Bengali numerals/words like 'পঞ্চাশ'->50, '১০০'->100."
            ),
          "availableAmount" to
            Schema.integer(
              description =
                "Cash available today in BDT if mentioned by user, otherwise 0."
            ),
          "boxDayNumber" to
            Schema.integer(
              description =
                "365-day box number (1..365) ONLY if user asked for a specific box number, otherwise 0."
            ),
          "note" to
            Schema.string(
              description = "Short Bengali note summarizing deposit reason if mentioned, else empty string."
            ),
        )
    )

  private val primaryActionModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = autoActionSchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
        },
    )
  }

  private val fallbackActionModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = autoActionSchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
        },
    )
  }

  /**
   * Parses natural Bengali/English user commands into structured database automation actions.
   * Uses strict Schema.obj JSON output via generateContentStream.
   */
  suspend fun parseAutoAction(
    userMessage: String,
    snapshot: AiFinancialSnapshot,
  ): AiAutoAction {
    val clean = userMessage.trim()
    if (clean.isEmpty()) return AiAutoAction(AiAutoActionType.NONE)

    val prompt =
      """
You are an intent parser for a Bangladeshi personal savings app ("My Savings Challenge").
Current user state: todayAvailable=৳${snapshot.todayAvailable}, todaySaved=৳${snapshot.todaySaved}, suggestedToday=৳${snapshot.suggestedTodayAmount}, challenge="${snapshot.challengeTitle}".

Parse the user's message and return ONLY the structured JSON action:
- If user explicitly instructs to save an amount (e.g. "৫০ টাকা জমা দাও", "১০০ রাখো", "save 50", "হাতে ২০০ আছে ১০০ জমা করো", "আজকে ৫০ সেভ করো"): actionType="save_money", saveAmount=amount.
- If user explicitly asks to complete a 365-day box (e.g. "৩৬৫ এর ৭৫ নম্বর বক্স জমা দাও", "box 40 done"): actionType="save_365_box", boxDayNumber=number, saveAmount=number.
- If user only tells cash in hand without asking to save yet (e.g. "আজকে হাতে ৫০০ টাকা আছে"): actionType="update_available", availableAmount=500.
- If user says they cannot save today (e.g. "আজকে পারব না", "আজকে টাকা নেই জমা দিতে পারব না", "skip today"): actionType="skip_today".
- If user asks a question ("আজকে কত টাকা রাখা উচিত?", "আমার হিসাব দেখাও?", "কেমন আছো?"): actionType="none".
- NEVER trigger save_money for hypotheticals or questions!
- Always convert Bengali digits (০-৯) or words (দশ=10, বিশ=20, পঞ্চাশ=50, একশ=100, দুইশ=200, পাঁচশ=500) to integers.

User message: "$clean"
""".trimIndent()

    return try {
      val jsonText =
        runWithFallback(primaryActionModel, fallbackActionModel) { model ->
          val buffer = StringBuilder()
          model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
          }
          buffer.toString()
        }
      if (jsonText.isBlank()) return AiAutoAction(AiAutoActionType.NONE)
      val json = JSONObject(jsonText)
      val actionType = AiAutoActionType.fromId(json.optString("actionType", "none"))
      val saveAmount = json.optInt("saveAmount", 0).coerceAtLeast(0)
      val availableAmount = json.optInt("availableAmount", 0).coerceAtLeast(0)
      val rawBox = json.optInt("boxDayNumber", 0)
      val boxNumber = if (rawBox in 1..365) rawBox else null
      val note = json.optString("note", "").trim()

      // Safety clamp: avoid invalid 0-amount save commands
      if (actionType == AiAutoActionType.SAVE_MONEY && saveAmount <= 0) {
        return AiAutoAction(AiAutoActionType.NONE)
      }
      if (actionType == AiAutoActionType.SAVE_365_BOX && boxNumber == null) {
        return AiAutoAction(AiAutoActionType.NONE)
      }
      AiAutoAction(
        type = actionType,
        saveAmount = if (actionType == AiAutoActionType.SAVE_365_BOX && boxNumber != null) boxNumber else saveAmount,
        availableAmount = availableAmount,
        boxDayNumber = boxNumber,
        note = note,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Auto-action parsing skipped: ${e.message}")
      AiAutoAction(AiAutoActionType.NONE)
    }
  }

  /**
   * Streams a real Monthly AI Financial Analysis Report grounded solely in recorded database entries.
   */
  suspend fun streamMonthlyFinancialReport(
    report: com.example.domain.MonthlyFinancialReport,
    userName: String,
    memories: List<AiMemoryEntity>,
    onPartialText: (String) -> Unit,
  ): String {
    val catSummary =
      if (report.categoryBreakdown.isEmpty()) "No expenses recorded this month."
      else report.categoryBreakdown.joinToString("\n") {
        "- ${it.label}: ৳${it.amount} (${"%.1f".format(it.percent)}%, ${it.count} entries)"
      }
    val budgetSummary =
      if (report.budgetItems.isEmpty()) "No budgets set for this month."
      else report.budgetItems.joinToString("\n") {
        "- ${it.label}: spent ৳${it.spentAmount} of ৳${it.limitAmount} (${it.usagePercent}%)"
      }
    val memSummary =
      if (memories.isEmpty()) "None"
      else memories.joinToString("; ") { it.content }

    val sysPrompt =
      """
You are "আমার সঞ্চয় বন্ধু", a caring, sharp Bangladeshi personal financial analyst for $userName.
Analyze ONLY the exact numbers provided below. Never invent any unrecorded expense or income.
Write warmly and politely in clear Bengali (use 'স্যার' occasionally). Never shame the user.
""".trimIndent()

    val userPrompt =
      """
Generate a crisp, practical Monthly AI Financial Report for ${report.monthKey} covering:
1. টাকা কোথায় গেল (Where the money went)
2. কোন খাতে সবচেয়ে বেশি খরচ হয়েছে (Top spending categories)
3. কত টাকা সঞ্চয় হয়েছে ও সঞ্চয়ের হার কেমন (Savings & rate)
4. কোথায় খরচ কমানোর সুযোগ আছে ও ছোট খরচের ধরন (Where to reduce expenses & small habits)
5. আগামী মাসের জন্য বাস্তবসম্মত বাজেট পরামর্শ (Practical budget plan for next month)

REAL RECORDED DATA (${report.monthKey}):
- Total Income: ৳${report.totalIncome}
- Total Expenses: ৳${report.totalExpense}
- Total Confirmed Savings Transfers: ৳${report.totalSavings}
- Savings Rate: ${report.savingsRatePercent}%
- Available Balance: ৳${report.availableBalance}
- Daily Avg Expense: ৳${report.avgDailyExpense}
- Daily Avg Savings: ৳${report.avgDailySavings}
- Previous Month Expense: ৳${report.prevMonthExpense}
- Expense Change vs Prev Month: ${report.expenseChangePercentVsPrev?.let { "$it%" } ?: "N/A (no prev record)"}
- Frequent Small Expenses Note: ${report.frequentSmallExpensesNote.ifBlank { "None" }}
- User Memories: $memSummary

EXPENSE BREAKDOWN:
$catSummary

BUDGET USAGE:
$budgetSummary
""".trimIndent()

    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)
    return runWithFallback(primary, fallback) { model ->
      val buf = StringBuilder()
      model.generateContentStream(userPrompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buf.append(delta)
          onPartialText(buf.toString())
        }
      }
      buf.toString().trim()
    }
  }

  /**
   * Streams a concise Bengali AI insight for the selected Daily Financial Report.
   */
  suspend fun streamDailyInsight(
    report: com.example.domain.DailyFinancialReport,
    userName: String,
    onPartialText: (String) -> Unit,
  ): String {
    val catSummary =
      if (report.categoryBreakdown.isEmpty()) "No expenses recorded on this date."
      else report.categoryBreakdown.joinToString(", ") { "${it.label}: ৳${it.amount}" }

    val sysPrompt =
      "You are 'আমার সঞ্চয় বন্ধু', a warm Bengali financial assistant for $userName. Write strictly 2–3 encouraging, practical sentences in Bengali based ONLY on the given real numbers. Never invent data or shame."

    val userPrompt =
      """
Date: ${report.dateKey}
Income: ৳${report.totalIncome} (Prev day: ৳${report.prevDayIncome})
Expenses: ৳${report.totalExpense} (Prev day: ৳${report.prevDayExpense}, diff: ৳${report.expenseDiffFromPrevDay})
Confirmed Savings: ৳${report.totalSavings} (Prev day: ৳${report.prevDaySavings})
Cumulative Available Balance: ৳${report.availableBalanceCumulative}
Breakdown: $catSummary
""".trimIndent()

    val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt)
    val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)
    return runWithFallback(primary, fallback) { model ->
      val buf = StringBuilder()
      model.generateContentStream(userPrompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buf.append(delta)
          onPartialText(buf.toString())
        }
      }
      buf.toString().trim()
    }
  }

  private val withdrawalAnalysisSchema =
    Schema.obj(
      properties =
        mapOf(
          "classification" to
            Schema.enumeration(
              values =
                com.example.domain.WithdrawalClassification.entries.map { it.id },
              description =
                "Classify the withdrawal reason fairly and empathetically: " +
                  "'essential' for medical, family emergency, food, rent, education, or urgent household needs; " +
                  "'important_non_urgent' for useful/necessary planned purchases or personal needs that could possibly be partial or delayed; " +
                  "'optional' for impulse shopping, luxury items, or non-urgent entertainment.",
            ),
          "adviceMessageBn" to
            Schema.string(
              description =
                "Warm, respectful, non-judgmental Bengali advice (3–4 short sentences, calling user 'স্যার' once). " +
                  "Explain clearly the real balance & target impact without shaming or pressuring. " +
                  "For essential needs, reassure and support the withdrawal as reasonable. " +
                  "For important non-urgent, discuss partial withdrawal or waiting. " +
                  "For optional, gently explain why waiting may help."
            ),
          "followUpQuestionBn" to
            Schema.string(
              description =
                "One short, caring Bengali follow-up question inviting the user to share more context or choose their next step."
            ),
          "alternativesBn" to
            Schema.array(
              items = Schema.string(description = "Short practical Bengali alternative option."),
              description = "2 to 3 respectful, practical alternatives or recovery ideas in Bengali.",
            ),
          "suggestedPartialAmount" to
            Schema.integer(
              description =
                "Suggested smaller partial withdrawal amount in BDT if helpful (0 if suggesting to wait completely, or equal to requestedAmount if essential)."
            ),
        )
    )

  private val primaryWithdrawalModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = withdrawalAnalysisSchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
        },
    )
  }

  private val fallbackWithdrawalModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = withdrawalAnalysisSchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
        },
    )
  }

  /**
   * Performs real Gemini AI analysis of a requested savings withdrawal.
   * Never withdraws automatically — returns empathetic structured guidance only.
   */
  suspend fun analyzeWithdrawalRequest(
    requestedAmount: Int,
    reason: String,
    extraContext: String,
    impact: com.example.domain.WithdrawalImpactResult,
    snapshot: AiFinancialSnapshot,
    memories: List<AiMemoryEntity>,
  ): com.example.domain.WithdrawalAiAnalysis {
    val memorySummary =
      if (memories.isEmpty()) "None"
      else memories.take(10).joinToString("; ") { it.content }

    val prompt =
      """
You are "আমার সঞ্চয় বন্ধু", a compassionate, intelligent Bangladeshi AI Savings Withdrawal Advisor for ${snapshot.userName}.
Analyze this withdrawal request using ONLY the real database numbers below.
NEVER shame, guilt, or pressure the user. NEVER force or auto-execute the withdrawal. The user always has full control.

REAL SAVINGS & GOAL STATE:
- Current Net Savings Balance (Active Challenge): ৳${impact.currentSavingsBalance}
- Requested Withdrawal Amount: ৳${impact.requestedAmount}
- Remaining Balance After Withdrawal: ৳${impact.remainingBalanceAfter}
- Original Savings Goal Target: ৳${impact.targetAmount}
- Previous Remaining Target: ৳${impact.previousRemainingTarget}
- New Remaining Target After Withdrawal: ৳${impact.newRemainingTarget}
- Remaining Days in Goal: ${impact.remainingDays}
- Previous Daily Needed: ৳${impact.previousDailyNeeded}
- New Daily Needed: ৳${impact.newDailyNeeded} (extra ৳${impact.extraDailyNeeded}/day)
- Estimated Completion Date at Previous Pace: ${impact.estimatedCompletionDateFormatted}
- Real Cash Available Balance (Income/Expense Ledger): ৳${snapshot.realAvailableBalance}
- This Month's Income: ৳${snapshot.monthIncome}, Expenses: ৳${snapshot.monthExpense}
- User Memories: $memorySummary

USER'S REASON: "$reason"
${if (extraContext.isNotBlank()) "ADDITIONAL CONTEXT FROM USER: \"$extraContext\"" else ""}

Provide warm, realistic, structured JSON analysis in Bengali following the schema.
""".trimIndent()

    val jsonText =
      runWithFallback(primaryWithdrawalModel, fallbackWithdrawalModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
      }

    if (jsonText.isBlank()) {
      throw IllegalStateException("Empty withdrawal analysis response")
    }

    val json = JSONObject(jsonText)
    val classification =
      com.example.domain.WithdrawalClassification.fromId(
        json.optString("classification", "important_non_urgent")
      )
    val adviceBn = json.optString("adviceMessageBn", "").trim()
    val followUpBn = json.optString("followUpQuestionBn", "").trim()
    val altArr = json.optJSONArray("alternativesBn")
    val alts = mutableListOf<String>()
    if (altArr != null) {
      for (i in 0 until altArr.length()) {
        val item = altArr.optString(i, "").trim()
        if (item.isNotEmpty()) alts.add(item)
      }
    }
    val suggestedPartial =
      json.optInt("suggestedPartialAmount", 0).coerceIn(0, impact.requestedAmount)

    return com.example.domain.WithdrawalAiAnalysis(
      requestedAmount = impact.requestedAmount,
      reason = reason.trim(),
      classification = classification,
      adviceMessageBn =
        adviceBn.ifBlank {
          "স্যার, আপনার অনুরোধটি আমি মনোযোগ দিয়ে দেখেছি। ৳${impact.requestedAmount} উত্তোলন করলে আপনার সঞ্চয় থাকবে ৳${impact.remainingBalanceAfter}। সিদ্ধান্ত সম্পূর্ণ আপনার।"
        },
      followUpQuestionBn =
        followUpBn.ifBlank { "এই বিষয়ে আর কিছু যোগ করতে চান, নাকি পরবর্তী ধাপে যাবেন?" },
      alternativesBn = alts,
      suggestedPartialAmount = suggestedPartial,
    )
  }

  companion object {
    const val DEFAULT_GREETING_BN =
      "আসসালামু আলাইকুম স্যার! 😊\nআজকের সঞ্চয় কেমন চলছে? আপনার হাতে আজ কত টাকা আছে? চলুন, আজকের জন্য সুন্দর একটা সঞ্চয় পরিকল্পনা করি।"

    const val SKIP_TODAY_REPLY_BN =
      "ঠিক আছে স্যার, আজকে কোনো সমস্যা নেই। নিজের প্রয়োজন আগে দেখুন। আগামীকাল আবার নতুন করে শুরু করব। 😊"

    fun friendlyUnavailableMessage(detail: String? = null): String {
      return if (detail.isNullOrBlank()) {
        "দুঃখিত স্যার, এই মুহূর্তে 'আমার সঞ্চয় বন্ধু' AI সেবায় সংযোগ করা যাচ্ছে না। একটু পর আবার চেষ্টা করুন।"
      } else {
        "দুঃখিত স্যার, AI সেবায় সাময়িক সমস্যা হয়েছে ($detail)। আপনার সব সঞ্চয় তথ্য সম্পূর্ণ নিরাপদ আছে।"
      }
    }
  }
}
