package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BudgetStatusItem
import com.example.domain.CategoryBreakdown
import com.example.domain.DailyChartPoint
import com.example.domain.MonthlyPeriodComparisonPoint
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo
import kotlin.math.max

/**
 * Interactive-style grouped Income vs Expense vs Savings bar chart rendered dynamically on Compose Canvas.
 */
@Composable
fun IncomeExpenseComparisonChart(
  points: List<MonthlyPeriodComparisonPoint>,
  modifier: Modifier = Modifier,
) {
  val maxVal = max(1, points.maxOfOrNull { max(it.income, max(it.expense, it.savings)) } ?: 1)

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(bottom = 10.dp),
    ) {
      ChartLegendDot("আয়", EmeraldBright)
      ChartLegendDot("খরচ", CoralError)
      ChartLegendDot("সঞ্চয়", GoldAccent)
    }

    if (points.all { it.income == 0 && it.expense == 0 && it.savings == 0 }) {
      Box(
        modifier = Modifier.fillMaxWidth().height(120.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "এখনো কোনো রেকর্ড নেই — আয় বা খরচ যোগ করলেই চার্ট দেখাবে",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      return
    }

    Canvas(modifier = Modifier.fillMaxWidth().height(145.dp)) {
      val groupCount = points.size.coerceAtLeast(1)
      val groupWidth = size.width / groupCount
      val barWidth = (groupWidth * 0.22f).coerceIn(4f, 18f)
      val gap = (barWidth * 0.3f).coerceAtLeast(2f)
      val usableHeight = size.height - 10f

      // Baseline
      drawLine(
        color = Color.Gray.copy(alpha = 0.25f),
        start = Offset(0f, usableHeight),
        end = Offset(size.width, usableHeight),
        strokeWidth = 2f,
      )

      points.forEachIndexed { idx, p ->
        val centerX = idx * groupWidth + groupWidth / 2f
        val startX = centerX - (barWidth * 1.5f + gap)

        val incH = (p.income.toFloat() / maxVal) * (usableHeight - 8f)
        val expH = (p.expense.toFloat() / maxVal) * (usableHeight - 8f)
        val savH = (p.savings.toFloat() / maxVal) * (usableHeight - 8f)

        if (incH > 0f) {
          drawRoundRect(
            color = EmeraldBright,
            topLeft = Offset(startX, usableHeight - incH),
            size = Size(barWidth, incH),
            cornerRadius = CornerRadius(4f, 4f),
          )
        }
        if (expH > 0f) {
          drawRoundRect(
            color = CoralError,
            topLeft = Offset(startX + barWidth + gap, usableHeight - expH),
            size = Size(barWidth, expH),
            cornerRadius = CornerRadius(4f, 4f),
          )
        }
        if (savH > 0f) {
          drawRoundRect(
            color = GoldAccent,
            topLeft = Offset(startX + (barWidth + gap) * 2f, usableHeight - savH),
            size = Size(barWidth, savH),
            cornerRadius = CornerRadius(4f, 4f),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEach { p ->
        Text(
          text = p.label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          modifier = Modifier.weight(1f),
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
      }
    }
  }
}

/**
 * Donut Pie Chart for Expense Category Breakdown with live percentages & legend.
 */
@Composable
fun ExpenseCategoryPieChart(
  breakdown: List<CategoryBreakdown>,
  totalExpense: Int,
  modifier: Modifier = Modifier,
) {
  if (breakdown.isEmpty() || totalExpense <= 0) {
    Box(
      modifier = modifier.fillMaxWidth().height(120.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "এই সময়ে কোনো খরচ রেকর্ড করা হয়নি",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Box(
      modifier = Modifier.size(136.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(136.dp)) {
        val strokeWidth = 28f
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        var startAngle = -90f
        breakdown.forEach { slice ->
          val sweep = (slice.amount.toFloat() / totalExpense.toFloat()) * 360f
          drawArc(
            color = Color(slice.colorHex),
            startAngle = startAngle,
            sweepAngle = sweep.coerceAtLeast(1.5f),
            useCenter = false,
            topLeft = topLeft,
            size = Size(diameter, diameter),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
          )
          startAngle += sweep
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "মোট খরচ",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "৳$totalExpense",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      breakdown.take(6).forEach { cat ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(cat.colorHex))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = cat.label,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = "৳${cat.amount} (${cat.percent.toInt()}%)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

/**
 * Smooth line chart for daily spending trend or daily savings trend within a selected month.
 */
@Composable
fun TrendLineChart(
  points: List<DailyChartPoint>,
  lineColor: Color = SkyInfo,
  emptyText: String = "কোনো তথ্য নেই",
  modifier: Modifier = Modifier,
) {
  val maxVal = max(1, points.maxOfOrNull { it.amount } ?: 1)
  if (points.isEmpty() || points.all { it.amount == 0 }) {
    Box(
      modifier = modifier.fillMaxWidth().height(100.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = emptyText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(115.dp)) {
      val count = points.size
      val usableH = size.height - 16f
      val stepX = if (count > 1) size.width / (count - 1).toFloat() else size.width

      val path = Path()
      val fillPath = Path()

      points.forEachIndexed { i, p ->
        val x = if (count > 1) i * stepX else size.width / 2f
        val y = usableH - (p.amount.toFloat() / maxVal) * (usableH - 10f)
        if (i == 0) {
          path.moveTo(x, y)
          fillPath.moveTo(x, usableH)
          fillPath.lineTo(x, y)
        } else {
          path.lineTo(x, y)
          fillPath.lineTo(x, y)
        }
        if (p.amount > 0) {
          drawCircle(color = lineColor, radius = 4f, center = Offset(x, y))
        }
      }

      if (count > 1) {
        fillPath.lineTo((count - 1) * stepX, usableH)
        fillPath.close()
        drawPath(path = fillPath, color = lineColor.copy(alpha = 0.14f))
        drawPath(path = path, color = lineColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
      }
      drawLine(
        color = Color.Gray.copy(alpha = 0.25f),
        start = Offset(0f, usableH),
        end = Offset(size.width, usableH),
        strokeWidth = 2f,
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = points.first().label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "সর্বোচ্চ: ৳$maxVal",
        style = MaterialTheme.typography.labelSmall,
        color = lineColor,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = points.last().label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/**
 * Animated progress bar showing monthly category budget usage with approaching/exceeded warning color.
 */
@Composable
fun BudgetUsageProgressBar(item: BudgetStatusItem, modifier: Modifier = Modifier) {
  val fractionTarget = (item.spentAmount.toFloat() / item.limitAmount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
  val animatedFraction by animateFloatAsState(
    targetValue = fractionTarget,
    animationSpec = tween(durationMillis = 550),
    label = "budget_bar",
  )
  val barColor =
    when {
      item.isExceeded -> CoralError
      item.isApproaching -> GoldAccent
      else -> EmeraldPrimary
    }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(item.colorHex)))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = item.label,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = "৳${item.spentAmount} / ৳${item.limitAmount} (${item.usagePercent}%)",
        style = MaterialTheme.typography.labelSmall,
        color = barColor,
        fontWeight = FontWeight.Bold,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(50))
          .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(animatedFraction)
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(barColor)
      )
    }
    if (item.isExceeded) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "⚠️ বাজেট অতিক্রম করেছে! (অতিরিক্ত: ৳${item.spentAmount - item.limitAmount})",
        style = MaterialTheme.typography.labelSmall,
        color = CoralError,
        fontWeight = FontWeight.SemiBold,
      )
    } else if (item.isApproaching) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "⚡ বাজেটের কাছাকাছি পৌঁছে গেছেন (বাকি: ৳${(item.limitAmount - item.spentAmount).coerceAtLeast(0)})",
        style = MaterialTheme.typography.labelSmall,
        color = GoldAccent,
      )
    }
  }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.SemiBold,
    )
  }
}
