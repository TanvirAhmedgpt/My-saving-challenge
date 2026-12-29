package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.DailyChartPoint
import com.example.domain.MonthlyChartPoint
import com.example.domain.SmartSavingsEngine
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

@Composable
fun GlassFintechCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val borderColor =
    if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (highlighted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
          else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
      ),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    content = content,
  )
}

@Composable
fun TanvirTopHeader(
  strings: AppStrings,
  language: AppLanguage,
  isDarkTheme: Boolean,
  streakDays: Int,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  userDisplayName: String = strings.ownerName,
  userPhotoBase64: String = "",
  userPhotoUrl: String = "",
  onAvatarClick: () -> Unit = {},
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      Surface(
        onClick = onAvatarClick,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = Modifier.testTag("header_user_avatar_btn"),
      ) {
        UserAvatarImage(
          displayName = userDisplayName,
          photoBase64 = userPhotoBase64,
          photoUrl = userPhotoUrl,
          size = 52.dp,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = strings.greetingPrefix,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = userDisplayName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.LocalFireDepartment,
              contentDescription = null,
              tint = GoldAccent,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "$streakDays ${strings.streakLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        onClick = onToggleLanguage,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.testTag("language_toggle_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Translate,
            contentDescription = strings.languageLabel,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (language == AppLanguage.BN) "বাং" else "EN",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Spacer(modifier = Modifier.width(4.dp))
      IconButton(
        onClick = onToggleTheme,
        modifier = Modifier.testTag("theme_toggle_btn"),
      ) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
          contentDescription = strings.darkModeLabel,
          tint = GoldAccent,
        )
      }
    }
  }
}

@Composable
fun AnimatedSavingsRing(
  progressPercent: Int,
  savedAmount: Int,
  language: AppLanguage,
  size: Dp = 148.dp,
) {
  val animatedSweep by
    animateFloatAsState(
      targetValue = (progressPercent.coerceIn(0, 100) / 100f) * 360f,
      animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
      label = "ring_sweep",
    )

  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val primaryColor = MaterialTheme.colorScheme.primary
  val accentColor = GoldAccent

  Box(
    modifier = Modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size)) {
      val strokePx = 14.dp.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      if (animatedSweep > 0f) {
        drawArc(
          brush = Brush.sweepGradient(listOf(primaryColor, EmeraldBright, accentColor, primaryColor)),
          startAngle = -90f,
          sweepAngle = animatedSweep,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$progressPercent%",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = SmartSavingsEngine.formatTaka(savedAmount, language),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun WeeklySavingsBarChart(
  points: List<DailyChartPoint>,
  modifier: Modifier = Modifier,
) {
  val maxVal = (points.maxOfOrNull { it.amount } ?: 0).coerceAtLeast(100)
  val barStart = EmeraldPrimary
  val barEnd = EmeraldBright
  val emptyTrack = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier.fillMaxWidth().height(130.dp),
    ) {
      if (points.isEmpty()) return@Canvas
      val count = points.size
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.44f).coerceAtLeast(14.dp.toPx())
      val chartHeight = size.height - 16.dp.toPx()

      points.forEachIndexed { index, pt ->
        val left = index * slotWidth + (slotWidth - barWidth) / 2f
        // Background track
        drawRoundRect(
          color = emptyTrack,
          topLeft = Offset(left, 8.dp.toPx()),
          size = Size(barWidth, chartHeight),
          cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )

        val ratio = (pt.amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
        val barH = if (pt.amount > 0) (chartHeight * ratio).coerceAtLeast(10.dp.toPx()) else 0f
        if (barH > 0f) {
          drawRoundRect(
            brush = Brush.verticalGradient(listOf(barEnd, barStart)),
            topLeft = Offset(left, 8.dp.toPx() + (chartHeight - barH)),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
    ) {
      points.forEach { pt ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (pt.amount > 0) "৳${pt.amount}" else "-",
            style = MaterialTheme.typography.labelSmall,
            color =
              if (pt.amount > 0) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = pt.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun MonthlySavingsLineChart(
  points: List<MonthlyChartPoint>,
  modifier: Modifier = Modifier,
) {
  val maxVal = (points.maxOfOrNull { it.amount } ?: 0).coerceAtLeast(500)
  val lineColor = GoldAccent
  val fillTop = GoldAccent.copy(alpha = 0.35f)
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
      if (points.size < 2) return@Canvas
      val padX = 18.dp.toPx()
      val padY = 14.dp.toPx()
      val usableW = size.width - padX * 2
      val usableH = size.height - padY * 2

      // Horizontal baseline guides
      for (i in 0..2) {
        val y = padY + (usableH * i / 2f)
        drawLine(gridColor, Offset(padX, y), Offset(size.width - padX, y), strokeWidth = 1.dp.toPx())
      }

      val coords =
        points.mapIndexed { idx, pt ->
          val x = padX + (usableW * idx / (points.size - 1).toFloat())
          val ratio = (pt.amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
          val y = padY + usableH * (1f - ratio)
          Offset(x, y)
        }

      val fillPath =
        Path().apply {
          moveTo(coords.first().x, padY + usableH)
          coords.forEach { lineTo(it.x, it.y) }
          lineTo(coords.last().x, padY + usableH)
          close()
        }
      drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent)),
      )

      val strokePath =
        Path().apply {
          moveTo(coords.first().x, coords.first().y)
          for (i in 1 until coords.size) {
            lineTo(coords[i].x, coords[i].y)
          }
        }
      drawPath(
        path = strokePath,
        color = lineColor,
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
      )

      coords.forEach { c ->
        drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = c)
        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = c)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      points.forEach { pt ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (pt.amount > 0) "৳${pt.amount}" else "৳0",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
          )
          Text(
            text = pt.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
