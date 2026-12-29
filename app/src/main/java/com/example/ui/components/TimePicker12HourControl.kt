package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.WithdrawalImpactCalculator
import java.util.Locale

/**
 * Reusable 12-hour AM/PM time selector adhering to 48.dp minimum touch targets.
 * Converts cleanly to/from 24-hour (hour24: 0..23, minute: 0..59).
 */
@Composable
fun TimePicker12HourControl(
  label: String,
  hour24: Int,
  minute: Int,
  onTimeChanged: (newHour24: Int, newMinute: Int) -> Unit,
  modifier: Modifier = Modifier,
  minuteStep: Int = 15,
  testTagPrefix: String = "time_picker",
) {
  val safeH = hour24.coerceIn(0, 23)
  val safeM = minute.coerceIn(0, 59)
  val isPm = safeH >= 12
  val hour12 =
    when {
      safeH == 0 -> 12
      safeH > 12 -> safeH - 12
      else -> safeH
    }

  fun toHour24(h12: Int, pm: Boolean): Int =
    when {
      !pm && h12 == 12 -> 0
      !pm -> h12
      pm && h12 == 12 -> 12
      else -> h12 + 12
    }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Rounded.Schedule,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          label,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          WithdrawalImpactCalculator.format12Hour(safeH, safeM),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Hour stepper (1..12)
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              val prevH = if (hour12 == 1) 12 else hour12 - 1
              onTimeChanged(toHour24(prevH, isPm), safeM)
            },
            modifier = Modifier.testTag("${testTagPrefix}_hour_minus"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "ঘণ্টা কমান")
          }
          Text(
            String.format(Locale.US, "%02d", hour12),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(
            onClick = {
              val nextH = if (hour12 == 12) 1 else hour12 + 1
              onTimeChanged(toHour24(nextH, isPm), safeM)
            },
            modifier = Modifier.testTag("${testTagPrefix}_hour_plus"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "ঘণ্টা বাড়ান")
          }
        }

        Text(
          ":",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )

        // Minute stepper
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              val nextM = (safeM - minuteStep + 60) % 60
              onTimeChanged(safeH, nextM)
            },
            modifier = Modifier.testTag("${testTagPrefix}_min_minus"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "মিনিট কমান")
          }
          Text(
            String.format(Locale.US, "%02d", safeM),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(
            onClick = {
              val nextM = (safeM + minuteStep) % 60
              onTimeChanged(safeH, nextM)
            },
            modifier = Modifier.testTag("${testTagPrefix}_min_plus"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "মিনিট বাড়ান")
          }
        }

        // AM / PM toggle pills
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          PeriodPill(
            text = "AM",
            selected = !isPm,
            onClick = { if (isPm) onTimeChanged(toHour24(hour12, false), safeM) },
            modifier = Modifier.testTag("${testTagPrefix}_am"),
          )
          PeriodPill(
            text = "PM",
            selected = isPm,
            onClick = { if (!isPm) onTimeChanged(toHour24(hour12, true), safeM) },
            modifier = Modifier.testTag("${testTagPrefix}_pm"),
          )
        }
      }
    }
  }
}

@Composable
private fun PeriodPill(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primary
      else MaterialTheme.colorScheme.surface,
    border =
      if (selected) null
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    modifier = modifier.heightIn(min = 48.dp).clickable(onClick = onClick),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 10.dp),
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
