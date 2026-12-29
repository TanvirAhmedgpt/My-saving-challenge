package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.SmartSavingsEngine
import com.example.ui.components.GlassFintechCard
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ChallengeFilter {
  ALL,
  REMAINING,
  COMPLETED,
}

@Composable
fun Challenge365Screen(
  uiState: MainUiState,
  strings: AppStrings,
  onConfirmBox: (Int) -> Unit,
) {
  val lang = uiState.settings.language
  val isBn = lang == AppLanguage.BN
  val completedMap = uiState.active365CompletedNumbers
  val completedDays = completedMap.size
  val totalSaved365 = completedMap.keys.sum()
  val remainingAmount365 = (SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL - totalSaved365).coerceAtLeast(0)
  val remainingCount = (365 - completedDays).coerceAtLeast(0)
  val percent365 = ((totalSaved365 * 100f) / SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL).toInt().coerceIn(0, 100)

  var selectedFilter by remember { mutableStateOf(ChallengeFilter.ALL) }
  var selectedRangeIndex by remember { mutableIntStateOf(0) } // 0 = All, 1=1..100, 2=101..200, 3=201..300, 4=301..365
  var pendingConfirmNumber by remember { mutableStateOf<Int?>(null) }
  var completedInfoNumber by remember { mutableStateOf<Int?>(null) }

  val rangeBounds =
    when (selectedRangeIndex) {
      1 -> 1..100
      2 -> 101..200
      3 -> 201..300
      4 -> 301..365
      else -> 1..365
    }

  val visibleNumbers =
    remember(selectedFilter, selectedRangeIndex, completedMap) {
      rangeBounds.filter { num ->
        val isDone = completedMap.containsKey(num)
        when (selectedFilter) {
          ChallengeFilter.ALL -> true
          ChallengeFilter.REMAINING -> !isDone
          ChallengeFilter.COMPLETED -> isDone
        }
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(5),
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item(span = { GridItemSpan(5) }) {
        Column {
          Text(
            text = strings.challenge365Title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.challenge365Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(12.dp))

          GlassFintechCard(highlighted = true) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = strings.totalSavings,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = SmartSavingsEngine.formatTaka(totalSaved365, lang),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldBright,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = strings.maxTotalLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = SmartSavingsEngine.formatTaka(SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent,
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              LinearProgressIndicator(
                progress = { percent365 / 100f },
                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                color = EmeraldPrimary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
              )

              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                ChallengeStatPill(strings.completedCountLabel, "$completedDays/365")
                ChallengeStatPill(strings.remainingCountLabel, "$remainingCount")
                ChallengeStatPill(strings.remainingAmount, "৳$remainingAmount365")
                ChallengeStatPill(strings.completionPercentLabel, "$percent365%")
              }

              Spacer(modifier = Modifier.height(12.dp))

              Button(
                onClick = {
                  val avail = uiState.todayAvailable
                  val remainingList = (1..365).filter { !completedMap.containsKey(it) }
                  if (remainingList.isNotEmpty()) {
                    val smartNum =
                      if (avail > 0) {
                        remainingList.lastOrNull { it <= (avail / 2).coerceAtLeast(10) }
                          ?: remainingList.first()
                      } else {
                        remainingList.first()
                      }
                    pendingConfirmNumber = smartNum
                  }
                },
                enabled = remainingCount > 0,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("smart_pick_365_btn"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.smartPickBtn, fontWeight = FontWeight.Bold)
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Filter Chips
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedFilter == ChallengeFilter.ALL,
              onClick = { selectedFilter = ChallengeFilter.ALL },
              label = { Text(strings.filterAll) },
            )
            FilterChip(
              selected = selectedFilter == ChallengeFilter.REMAINING,
              onClick = { selectedFilter = ChallengeFilter.REMAINING },
              label = { Text("${strings.filterRemaining} ($remainingCount)") },
            )
            FilterChip(
              selected = selectedFilter == ChallengeFilter.COMPLETED,
              onClick = { selectedFilter = ChallengeFilter.COMPLETED },
              label = { Text("${strings.filterCompleted} ($completedDays)") },
            )
          }

          // Range Quick Filters
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val rangeLabels =
              listOf(
                if (isBn) "সব রেঞ্জ" else "All Ranges",
                "৳1–100",
                "৳101–200",
                "৳201–300",
                "৳301–365",
              )
            rangeLabels.forEachIndexed { idx, label ->
              FilterChip(
                selected = selectedRangeIndex == idx,
                onClick = { selectedRangeIndex = idx },
                label = { Text(label) },
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
        }
      }

      items(visibleNumbers, key = { it }) { num ->
        val isCompleted = completedMap.containsKey(num)
        Surface(
          modifier =
            Modifier.aspectRatio(1f)
              .clip(RoundedCornerShape(14.dp))
              .clickable {
                if (isCompleted) {
                  completedInfoNumber = num
                } else {
                  pendingConfirmNumber = num
                }
              }
              .testTag("box_365_$num"),
          shape = RoundedCornerShape(14.dp),
          color =
            if (isCompleted) EmeraldPrimary.copy(alpha = 0.24f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
          border =
            BorderStroke(
              1.2.dp,
              if (isCompleted) EmeraldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            ),
        ) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .then(
                  if (isCompleted)
                    Modifier.background(
                      Brush.verticalGradient(
                        listOf(EmeraldPrimary.copy(alpha = 0.35f), EmeraldPrimary.copy(alpha = 0.15f))
                      )
                    )
                  else Modifier
                ),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "৳$num",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isCompleted) EmeraldBright else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              if (isCompleted) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = "Completed",
                  tint = EmeraldBright,
                  modifier = Modifier.size(13.dp),
                )
              }
            }
          }
        }
      }

      item(span = { GridItemSpan(5) }) {
        Spacer(modifier = Modifier.height(14.dp))
      }
    }
  }

  // Confirmation Dialog for selecting uncompleted number
  pendingConfirmNumber?.let { num ->
    val newTotal = totalSaved365 + num
    AlertDialog(
      onDismissRequest = { pendingConfirmNumber = null },
      title = { Text(strings.confirmBoxTitle, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (isBn)
            "তানভীর, আপনি কি আজ #$num নম্বর বক্স (৳$num) সেভ করতে চান?\n\nজমার পর ৩৬৫-চ্যালেঞ্জ মোট সঞ্চয় হবে: ৳$newTotal"
          else
            "Tanvir, confirm saving Box #$num (৳$num)?\n\nNew 365-Day Challenge total will be: ৳$newTotal"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onConfirmBox(num)
            pendingConfirmNumber = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        ) {
          Text(strings.confirmBoxAccept, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingConfirmNumber = null }) {
          Text(strings.confirmBoxCancel)
        }
      },
    )
  }

  // Info Dialog if user taps an already completed number (prevents double selection)
  completedInfoNumber?.let { num ->
    val entry = completedMap[num]
    val dateStr =
      entry?.let {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(it.completedAt))
      } ?: ""
    AlertDialog(
      onDismissRequest = { completedInfoNumber = null },
      icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldBright) },
      title = { Text("বক্স #$num (৳$num)") },
      text = {
        Text(
          if (isBn) "${strings.alreadyCompletedMsg}\nসম্পন্ন হয়েছে: $dateStr\n(একই নম্বর দ্বিতীয়বার সিলেক্ট করা যাবে না)"
          else "${strings.alreadyCompletedMsg}\nCompleted on: $dateStr\n(Duplicate selection is prevented)"
        )
      },
      confirmButton = {
        TextButton(onClick = { completedInfoNumber = null }) {
          Text("OK")
        }
      },
    )
  }
}

@Composable
private fun ChallengeStatPill(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
