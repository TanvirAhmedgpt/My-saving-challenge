package com.example.ai

enum class AiPersonality(
  val id: String,
  val titleBn: String,
  val titleEn: String,
  val descBn: String,
  val descEn: String,
  val styleInstruction: String,
) {
  AUTO(
    id = "auto",
    titleBn = "Auto Smart Mode (স্বয়ংক্রিয়)",
    titleEn = "Auto Smart Mode",
    descBn = "আপনার পরিস্থিতি, মুড ও সঞ্চয় অনুযায়ী AI নিজেই সেরা কথা বলার ধরন বেছে নেবে।",
    descEn = "Automatically adapts tone based on your savings, mood, and cash in hand.",
    styleInstruction =
      "AUTOMATIC ADAPTIVE MODE: Choose the best tone dynamically for this exact moment — " +
        "if cash is tight, user skipped, or missed days, be a deeply warm, caring, zero-pressure friend; " +
        "if user saved well, hit a milestone, or completed a 365 box, be an uplifting motivational coach; " +
        "if user asks for calculations, reports, or plans, be a sharp, polite numbers-focused advisor; " +
        "otherwise talk naturally like a close, caring Bengali friend checking in on his day. Always address the user respectfully as 'স্যার' occasionally.",
  ),
  FRIENDLY_COMPANION(
    id = "friendly_companion",
    titleBn = "Friendly Companion",
    titleEn = "Friendly Companion",
    descBn = "বন্ধুর মতো আন্তরিক ও যত্নশীলভাবে কথা বলবে।",
    descEn = "Warm, caring, and friendly like a close companion.",
    styleInstruction =
      "Speak warmly like a loyal, caring Bengali friend. Use polite, friendly language, call the user 'স্যার' occasionally, and add gentle warmth with occasional soft emojis like 😊 or 🌱 (never overdo emojis).",
  ),
  PROFESSIONAL_ADVISOR(
    id = "professional_advisor",
    titleBn = "Professional Advisor",
    titleEn = "Professional Advisor",
    descBn = "ভদ্র, গোছানো ও হিসাবভিত্তিক পরামর্শ দেবে।",
    descEn = "Polite, structured, and numbers-focused guidance.",
    styleInstruction =
      "Speak politely like a calm, sharp Bangladeshi personal financial advisor. Use 'স্যার' respectfully, lead with exact numbers from the user's real data, and offer crisp practical calculations without sounding cold.",
  ),
  MOTIVATIONAL_COACH(
    id = "motivational_coach",
    titleBn = "Motivational Coach",
    descBn = "ইতিবাচক ও উৎসাহব্যঞ্জক কথা বলে আত্মবিশ্বাস বাড়াবে।",
    titleEn = "Motivational Coach",
    descEn = "Encouraging and uplifting without adding pressure.",
    styleInstruction =
      "Speak like a positive, encouraging Bengali savings coach. Celebrate every small win, use 'স্যার' occasionally, keep hope high even on tough days, and never guilt-trip or pressure the user.",
  ),
  GENTLE_REMINDER(
    id = "gentle_reminder",
    titleBn = "Gentle Reminder",
    titleEn = "Gentle Reminder",
    descBn = "খুব নরম ও সংক্ষিপ্তভাবে মনে করিয়ে দেবে।",
    descEn = "Soft, concise, and calm daily check-ins.",
    styleInstruction =
      "Speak very softly, briefly, and gently in Bengali. Use 'স্যার' occasionally. Keep answers short (2-4 gentle sentences), calm, and comforting.",
  );

  companion object {
    fun fromId(id: String): AiPersonality =
      entries.firstOrNull { it.id == id } ?: AUTO
  }
}

enum class AiMemoryCategory(
  val id: String,
  val labelBn: String,
  val labelEn: String,
) {
  GOAL("goal", "সঞ্চয় লক্ষ্য", "Savings Goal"),
  PREFERRED_DAILY("preferred_daily", "পছন্দের দৈনিক সঞ্চয়", "Preferred Daily Amount"),
  DIFFICULTY("difficulty", "আগের অসুবিধা", "Past Difficulty"),
  PLANNED_EXPENSE("planned_expense", "আসন্ন পরিকল্পিত খরচ", "Planned Expense"),
  ADVICE("advice", "আগের পরামর্শ", "Previous Advice"),
  STYLE("style", "কথোপকথনের পছন্দ", "Conversation Style"),
  CUSTOM("custom", "অন্যান্য তথ্য", "Other Note");

  companion object {
    fun fromId(id: String): AiMemoryCategory =
      entries.firstOrNull { it.id == id } ?: CUSTOM
  }
}

sealed interface AiChatUiState {
  data object Idle : AiChatUiState
  data object Loading : AiChatUiState
  data class Streaming(val partialText: String) : AiChatUiState
  data class Error(val message: String, val isFriendlyOfflineFallback: Boolean = false) : AiChatUiState
}

data class AiFinancialSnapshot(
  val userName: String,
  val challengeTitle: String,
  val methodLabel: String,
  val targetAmount: Int,
  val actualSavedTotal: Int,
  val actualSavedAllChallenges: Int,
  val remainingTarget: Int,
  val totalTargetDays: Int,
  val completedDays: Int,
  val remainingDays: Int,
  val todayAvailable: Int,
  val todaySaved: Int,
  val suggestedTodayAmount: Int,
  val streakDays: Int,
  val completed365Boxes: Int,
  val last7DaysTotal: Int,
  val thisMonthTotal: Int,
  val recentTransactionsSummary: String,
  val recentDifficultiesNote: String,
  // Real income / expense / budget analytics (zero-hallucination grounded)
  val openingBalance: Int = 0,
  val realAvailableBalance: Int = 0,
  val todayIncome: Int = 0,
  val todayExpense: Int = 0,
  val monthIncome: Int = 0,
  val monthExpense: Int = 0,
  val monthSavings: Int = 0,
  val prevMonthExpense: Int = 0,
  val monthExpenseChangePct: Int? = null,
  val topExpenseCategoriesSummary: String = "No expenses recorded yet.",
  val budgetAlertsSummary: String = "No budget alerts.",
  val frequentSmallExpensesNote: String = "",
  val isDeveloperAccount: Boolean = false,
)

data class PendingLowSavingsContext(
  val availableToday: Int,
  val savedToday: Int,
  val suggestedAmount: Int,
)

data class ExtractedMemoryItem(
  val category: AiMemoryCategory,
  val content: String,
)

data class AiLiveReaction(
  val titleBn: String,
  val text: String,
  val isLoading: Boolean = false,
  val isStreaming: Boolean = false,
  val isError: Boolean = false,
  val badgeBn: String = "Auto AI",
  val quickActionLabels: List<String> = emptyList(),
  val autoSavedSummaryBn: String? = null,
  val isDeveloperMentorPersona: Boolean = false,
)

enum class AiAutoActionType(val id: String) {
  NONE("none"),
  SAVE_MONEY("save_money"),
  SAVE_365_BOX("save_365_box"),
  UPDATE_AVAILABLE("update_available"),
  SKIP_TODAY("skip_today");

  companion object {
    fun fromId(id: String): AiAutoActionType =
      entries.firstOrNull { it.id == id } ?: NONE
  }
}

data class AiAutoAction(
  val type: AiAutoActionType,
  val saveAmount: Int = 0,
  val availableAmount: Int = 0,
  val boxDayNumber: Int? = null,
  val note: String = "",
)
