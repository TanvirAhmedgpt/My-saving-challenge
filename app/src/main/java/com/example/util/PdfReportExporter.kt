package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.AppLanguage
import com.example.domain.DailyFinancialReport
import com.example.domain.FinanceReportEngine
import com.example.domain.MonthlyFinancialReport
import com.example.domain.YearlyFinancialReport

/**
 * Generates real, multi-page Bengali/English PDF financial reports via Android's built-in PdfDocument
 * and writes them directly to a user-selected SAF Uri (zero storage permissions required).
 */
object PdfReportExporter {

  private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
  private const val PAGE_HEIGHT = 842 // A4 height in points
  private const val MARGIN = 40f

  fun writeDailyReportPdf(
    context: Context,
    uri: Uri,
    report: DailyFinancialReport,
    ownerName: String,
    aiInsight: String,
    language: AppLanguage,
  ): Result<Unit> {
    val lines = mutableListOf<String>()
    lines.add("তারিখ: ${report.dateKey}")
    lines.add("মোট আয়: ৳${report.totalIncome}")
    lines.add("মোট খরচ: ৳${report.totalExpense}")
    lines.add("মোট সঞ্চয় (নিশ্চিত ট্রান্সফার): ৳${report.totalSavings}")
    lines.add("অবশিষ্ট প্রকৃত ব্যালেন্স: ৳${report.availableBalanceCumulative}")
    lines.add("সঞ্চয় হার: ${report.savingsRatePercent}%")
    lines.add("আগের দিনের তুলনায় খরচের পরিবর্তন: ৳${report.expenseDiffFromPrevDay}")
    lines.add("")
    lines.add("--- ক্যাটাগরি অনুযায়ী খরচ ---")
    if (report.categoryBreakdown.isEmpty()) {
      lines.add("কোনো খরচ রেকর্ড হয়নি।")
    } else {
      report.categoryBreakdown.forEach {
        lines.add("• ${it.label}: ৳${it.amount} (${"%.1f".format(it.percent)}%)")
      }
    }
    lines.add("")
    lines.add("--- লেনদেনের তালিকা ---")
    if (report.entries.isEmpty()) {
      lines.add("এই দিনে কোনো লেনদেন নেই।")
    } else {
      report.entries.forEach { e ->
        val prefix = when (e.type) {
          com.example.domain.FinanceLedgerType.INCOME -> "[আয় +]"
          com.example.domain.FinanceLedgerType.EXPENSE -> "[খরচ -]"
          com.example.domain.FinanceLedgerType.SAVINGS -> "[সঞ্চয়]"
        }
        lines.add("$prefix ${e.title}: ৳${e.amount} (${e.subtitle})")
      }
    }
    if (aiInsight.isNotBlank()) {
      lines.add("")
      lines.add("--- AI আর্থিক বিশ্লেষণ ---")
      lines.add(aiInsight)
    }

    val title = if (language == AppLanguage.BN) "দৈনিক আর্থিক রিপোর্ট" else "Daily Financial Report"
    return renderLinesToPdf(context, uri, title, ownerName, lines)
  }

  fun writeMonthlyReportPdf(
    context: Context,
    uri: Uri,
    report: MonthlyFinancialReport,
    ownerName: String,
    aiAnalysis: String,
    language: AppLanguage,
  ): Result<Unit> {
    val periodName = FinanceReportEngine.monthDisplayName(report.year, report.month, language)
    val lines = mutableListOf<String>()
    lines.add("সময়কাল: $periodName")
    lines.add("মোট মাসিক আয়: ৳${report.totalIncome}")
    lines.add("মোট মাসিক খরচ: ৳${report.totalExpense}")
    lines.add("মোট মাসিক সঞ্চয়: ৳${report.totalSavings}")
    lines.add("বর্তমান অবশিষ্ট ব্যালেন্স: ৳${report.availableBalance}")
    lines.add("মাসিক সঞ্চয় হার: ${report.savingsRatePercent}%")
    lines.add("দৈনিক গড় খরচ: ৳${report.avgDailyExpense}")
    lines.add("দৈনিক গড় সঞ্চয়: ৳${report.avgDailySavings}")
    report.highestCategory?.let {
      lines.add("সর্বোচ্চ খরচের খাত: ${it.label} (৳${it.amount})")
    }
    report.lowestCategory?.let {
      lines.add("সর্বনিম্ন খরচের খাত: ${it.label} (৳${it.amount})")
    }
    report.expenseChangePercentVsPrev?.let {
      val dir = if (it >= 0) "+$it% বেশি" else "$it% কম"
      lines.add("গত মাসের তুলনায় খরচ: $dir (গত মাস: ৳${report.prevMonthExpense})")
    }
    if (report.frequentSmallExpensesNote.isNotBlank()) {
      lines.add(report.frequentSmallExpensesNote)
    }
    lines.add("")
    lines.add("--- ক্যাটাগরি অনুযায়ী মাসিক খরচ ---")
    if (report.categoryBreakdown.isEmpty()) {
      lines.add("এই মাসে কোনো খরচ রেকর্ড হয়নি।")
    } else {
      report.categoryBreakdown.forEach {
        lines.add("• ${it.label}: ৳${it.amount} (${"%.1f".format(it.percent)}%, ${it.count} বার)")
      }
    }
    if (report.budgetItems.isNotEmpty()) {
      lines.add("")
      lines.add("--- বাজেট বনাম খরচ ---")
      report.budgetItems.forEach { b ->
        val flag = when {
          b.isExceeded -> " [অতিক্রম!]"
          b.isApproaching -> " [সতর্কতা]"
          else -> ""
        }
        lines.add("• ${b.label}: ৳${b.spentAmount} / ৳${b.limitAmount} (${b.usagePercent}%)$flag")
      }
    }
    if (aiAnalysis.isNotBlank()) {
      lines.add("")
      lines.add("--- মাসিক AI আর্থিক রিপোর্ট ও পরামর্শ ---")
      lines.add(aiAnalysis)
    }

    val title = if (language == AppLanguage.BN) "মাসিক আর্থিক রিপোর্ট" else "Monthly Financial Report"
    return renderLinesToPdf(context, uri, title, ownerName, lines)
  }

  fun writeYearlyReportPdf(
    context: Context,
    uri: Uri,
    report: YearlyFinancialReport,
    ownerName: String,
    language: AppLanguage,
  ): Result<Unit> {
    val lines = mutableListOf<String>()
    lines.add("বছর: ${report.year}")
    lines.add("মোট বার্ষিক আয়: ৳${report.totalIncome}")
    lines.add("মোট বার্ষিক খরচ: ৳${report.totalExpense}")
    lines.add("মোট বার্ষিক সঞ্চয়: ৳${report.totalSavings}")
    report.highestSpendingMonth?.let {
      lines.add("সর্বোচ্চ খরচের মাস: ${it.label} (৳${it.expense})")
    }
    report.lowestSpendingMonth?.let {
      lines.add("সর্বনিম্ন খরচের মাস: ${it.label} (৳${it.expense})")
    }
    report.savingsGrowthPercent?.let {
      lines.add("সঞ্চয় প্রবৃদ্ধি (আগের বছরের তুলনায়): ${if (it >= 0) "+$it%" else "$it%"}")
    }
    lines.add("")
    lines.add("--- মাসওয়ারি বিবরণ ---")
    report.monthlyBreakdown.forEach { m ->
      if (m.income > 0 || m.expense > 0 || m.savings > 0) {
        lines.add("• ${m.label}: আয় ৳${m.income} | খরচ ৳${m.expense} | সঞ্চয় ৳${m.savings}")
      }
    }
    lines.add("")
    lines.add("--- বার্ষিক ক্যাটাগরি খরচ ---")
    if (report.categoryBreakdown.isEmpty()) {
      lines.add("এই বছরে কোনো খরচ রেকর্ড হয়নি।")
    } else {
      report.categoryBreakdown.forEach {
        lines.add("• ${it.label}: ৳${it.amount} (${"%.1f".format(it.percent)}%)")
      }
    }

    val title = if (language == AppLanguage.BN) "বার্ষিক আর্থিক রিপোর্ট" else "Yearly Financial Report"
    return renderLinesToPdf(context, uri, title, ownerName, lines)
  }

  private fun renderLinesToPdf(
    context: Context,
    uri: Uri,
    title: String,
    ownerName: String,
    lines: List<String>,
  ): Result<Unit> {
    return runCatching {
      val doc = PdfDocument()
      val contentWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

      val headerBgPaint = Paint().apply { color = Color.parseColor("#070E1A") }
      val accentPaint = Paint().apply { color = Color.parseColor("#10B981") }
      val titlePaint = Paint().apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
      }
      val subTitlePaint = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 11f
        isAntiAlias = true
      }
      val bodyPaint = TextPaint().apply {
        color = Color.parseColor("#0F172A")
        textSize = 11.5f
        isAntiAlias = true
      }
      val footerPaint = Paint().apply {
        color = Color.parseColor("#64748B")
        textSize = 9f
        isAntiAlias = true
      }

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas: Canvas = page.canvas

      // Draw stylish fintech header on page 1
      canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, headerBgPaint)
      canvas.drawRect(0f, 80f, PAGE_WIDTH.toFloat(), 84f, accentPaint)
      canvas.drawText(title, MARGIN, 38f, titlePaint)
      canvas.drawText("My Savings Challenge • $ownerName", MARGIN, 62f, subTitlePaint)

      var y = 108f

      lines.forEach { rawLine ->
        val textToDraw = if (rawLine.isBlank()) " " else rawLine
        val staticLayout =
          StaticLayout.Builder.obtain(textToDraw, 0, textToDraw.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()

        val blockHeight = staticLayout.height.toFloat()
        if (y + blockHeight > PAGE_HEIGHT - 55f) {
          canvas.drawText("Page $pageNumber • My Savings Challenge", MARGIN, PAGE_HEIGHT - 22f, footerPaint)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = MARGIN
        }
        canvas.save()
        canvas.translate(MARGIN, y)
        staticLayout.draw(canvas)
        canvas.restore()
        y += blockHeight + 5f
      }

      canvas.drawText("Page $pageNumber • My Savings Challenge", MARGIN, PAGE_HEIGHT - 22f, footerPaint)
      doc.finishPage(page)

      context.contentResolver.openOutputStream(uri)?.use { out ->
        doc.writeTo(out)
      } ?: error("Could not open PDF output stream")
      doc.close()
    }
  }
}
