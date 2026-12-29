package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.ChallengeStatus
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.ui.components.GlassFintechCard
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartPlannerScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onAddChallenge: (title: String, method: SavingsMethod, target: Int, days: Int) -> Unit,
  onSwitchChallenge: (Long) -> Unit,
  onTogglePauseChallenge: (Long) -> Unit,
) {
  val lang = uiState.settings.language
  val isBn = lang == AppLanguage.BN
  val activeChallenge = uiState.activeChallenge

  // Smart Calculator State (pre-populated from live active challenge)
  var calcTargetText by remember(activeChallenge?.id) {
    mutableStateOf((activeChallenge?.targetAmount ?: 50000).toString())
  }
  var calcSavedText by remember(uiState.totalSavedActive) {
    mutableStateOf(uiState.totalSavedActive.toString())
  }
  var calcDaysText by remember(uiState.remainingDaysCount) {
    mutableStateOf(uiState.remainingDaysCount.coerceAtLeast(1).toString())
  }
  var calcAvailableText by remember {
    mutableStateOf((if (uiState.todayAvailable > 0) uiState.todayAvailable else 200).toString())
  }

  val calcTarget = calcTargetText.toIntOrNull()?.coerceAtLeast(0) ?: 50000
  val calcSaved = calcSavedText.toIntOrNull()?.coerceAtLeast(0) ?: 0
  val calcDays = calcDaysText.toIntOrNull()?.coerceAtLeast(1) ?: 150
  val calcAvailable = calcAvailableText.toIntOrNull()?.coerceAtLeast(0) ?: 0

  val calcResult =
    remember(calcTarget, calcSaved, calcDays, calcAvailable) {
      SmartSavingsEngine.calculateSmartSuggestion(
        availableToday = calcAvailable,
        targetAmount = calcTarget,
        savedSoFar = calcSaved,
        totalTargetDays = calcDays,
        completedDaysCount = 0,
      )
    }

  val weeklySum = uiState.weeklyChart.sumOf { it.amount }
  val currentMonthSum = uiState.monthlyChart.lastOrNull()?.amount ?: 0
  val avgSave =
    if (uiState.allTransactions.isNotEmpty())
      uiState.allTransactions.sumOf { it.amount } / uiState.allTransactions.size
    else 0
  val bestDeposit = uiState.allTransactions.maxOfOrNull { it.amount } ?: 0

  var showNewChallengeDialog by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = strings.plannerTitle,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      // Smart Savings Calculator
      item {
        GlassFintechCard(highlighted = true) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.Calculate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.smartCalcTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = calcTargetText,
                onValueChange = { if (it.all(Char::isDigit)) calcTargetText = it },
                label = { Text(if (isBn) "টার্গেট (৳)" else "Target (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = calcSavedText,
                onValueChange = { if (it.all(Char::isDigit)) calcSavedText = it },
                label = { Text(if (isBn) "জমা হয়েছে (৳)" else "Saved (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = calcDaysText,
                onValueChange = { if (it.all(Char::isDigit)) calcDaysText = it },
                label = { Text(if (isBn) "বাকি দিন" else "Days Left") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = calcAvailableText,
                onValueChange = { if (it.all(Char::isDigit)) calcAvailableText = it },
                label = { Text(if (isBn) "হাতে টাকা (৳)" else "Cash Today (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column {
                    Text(
                      text = if (isBn) "টার্গেট অনুযায়ী দৈনিক" else "Target Daily Need",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = "৳${calcResult.dailyTargetNeeded}/day",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = if (isBn) "সাশ্রয়ী পরামর্শ" else "Affordable Today",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = "৳${calcResult.suggestedAmount}",
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = EmeraldBright,
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text =
                    if (isBn)
                      "সম্ভাব্য শেষ তারিখ: ${calcResult.estimatedCompletionDateFormatted} (${calcResult.estimatedCompletionDays} দিন)"
                    else
                      "Est. Completion: ${calcResult.estimatedCompletionDateFormatted} (${calcResult.estimatedCompletionDays} days)",
                  style = MaterialTheme.typography.labelMedium,
                  color = GoldAccent,
                  fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (isBn) calcResult.adviceBn else calcResult.adviceEn,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }

      // Weekly & Monthly Reports
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = strings.reportsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              ReportMetric(
                label = if (isBn) "গত ৭ দিন" else "Last 7 Days",
                value = SmartSavingsEngine.formatTaka(weeklySum, lang),
              )
              ReportMetric(
                label = if (isBn) "চলতি মাস" else "This Month",
                value = SmartSavingsEngine.formatTaka(currentMonthSum, lang),
              )
              ReportMetric(
                label = if (isBn) "গড় জমা" else "Avg Save",
                value = SmartSavingsEngine.formatTaka(avgSave, lang),
              )
              ReportMetric(
                label = if (isBn) "সর্বোচ্চ" else "Best Save",
                value = SmartSavingsEngine.formatTaka(bestDeposit, lang),
              )
            }
          }
        }
      }

      // Achievement Badges
      item {
        Text(
          text = strings.badgesTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          maxItemsInEachRow = 2,
        ) {
          uiState.badges.forEach { badge ->
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(18.dp),
              color =
                if (badge.unlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surface,
              border =
                BorderStroke(
                  1.dp,
                  if (badge.unlocked) EmeraldBright
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                ),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (badge.unlocked) GoldAccent else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = badge.progressText,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      if (badge.unlocked) EmeraldBright
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = if (isBn) badge.titleBn else badge.titleEn,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (isBn) badge.descBn else badge.descEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Multiple Savings Challenges Manager
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.challengesTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          OutlinedButton(
            onClick = { showNewChallengeDialog = true },
            modifier = Modifier.testTag("add_challenge_btn"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.addChallengeBtn)
          }
        }
      }

      items(uiState.challenges.size) { index ->
        val challenge = uiState.challenges[index]
        val isActive = challenge.id == activeChallenge?.id
        val isPaused = challenge.statusId == ChallengeStatus.PAUSED.id
        val savedForThis =
          uiState.allTransactions.filter { it.challengeId == challenge.id }.sumOf { it.amount }

        GlassFintechCard(highlighted = isActive) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = challenge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${SmartSavingsEngine.formatTaka(savedForThis, lang)} / ${SmartSavingsEngine.formatTaka(challenge.targetAmount, lang)}",
                style = MaterialTheme.typography.bodySmall,
                color = EmeraldBright,
              )
              Text(
                text = AppStrings.methodLabel(SavingsMethod.fromId(challenge.methodId), lang),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { onTogglePauseChallenge(challenge.id) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Icon(
                  imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isPaused) strings.resumeBtn else strings.pauseBtn)
              }
              if (!isActive) {
                Button(
                  onClick = { onSwitchChallenge(challenge.id) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text(if (isBn) "সিলেক্ট" else "Use")
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }

  if (showNewChallengeDialog) {
    var title by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(SavingsMethod.CUSTOM_TARGET) }
    var targetText by remember { mutableStateOf("25000") }
    var daysText by remember { mutableStateOf("180") }

    AlertDialog(
      onDismissRequest = { showNewChallengeDialog = false },
      title = { Text(strings.addChallengeBtn, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(if (isBn) "চ্যালেঞ্জের নাম" else "Challenge Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SavingsMethod.entries.forEach { m ->
              FilterChip(
                selected = method == m,
                onClick = {
                  method = m
                  if (m == SavingsMethod.CHALLENGE_365) {
                    targetText = SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL.toString()
                    daysText = "365"
                  }
                },
                label = { Text(AppStrings.methodLabel(m, lang)) },
              )
            }
          }
          OutlinedTextField(
            value = targetText,
            onValueChange = { if (it.all(Char::isDigit)) targetText = it },
            label = { Text(if (isBn) "টার্গেট (৳)" else "Target (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = daysText,
            onValueChange = { if (it.all(Char::isDigit)) daysText = it },
            label = { Text(if (isBn) "দিন সংখ্যা" else "Target Days") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddChallenge(
              title,
              method,
              targetText.toIntOrNull()?.coerceAtLeast(100) ?: 10000,
              daysText.toIntOrNull()?.coerceAtLeast(1) ?: 90,
            )
            showNewChallengeDialog = false
          }
        ) {
          Text(if (isBn) "তৈরি করুন" else "Create")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewChallengeDialog = false }) {
          Text(strings.confirmBoxCancel)
        }
      },
    )
  }
}

@Composable
private fun ReportMetric(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = EmeraldBright,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
