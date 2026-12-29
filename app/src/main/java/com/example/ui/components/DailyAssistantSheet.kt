package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyAssistantSheet(
  uiState: MainUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirmSave: (
    availableToday: Int,
    saveAmount: Int,
    suggestedAmount: Int,
    note: String,
    boxDayNumber: Int?,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val lang = uiState.settings.language
  val isBn = lang == AppLanguage.BN
  val activeChallenge = uiState.activeChallenge
  val targetAmount = activeChallenge?.targetAmount ?: SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
  val targetDays = activeChallenge?.targetDays ?: 365
  val is365Challenge =
    activeChallenge?.let { SavingsMethod.fromId(it.methodId) } == SavingsMethod.CHALLENGE_365

  var availableText by remember {
    mutableStateOf(if (uiState.todayAvailable > 0) uiState.todayAvailable.toString() else "200")
  }
  val availableInt = availableText.toIntOrNull()?.coerceAtLeast(0) ?: 0

  val suggestion =
    remember(
      availableInt,
      targetAmount,
      uiState.totalSavedActive,
      targetDays,
      uiState.completedDaysCount,
    ) {
      SmartSavingsEngine.calculateSmartSuggestion(
        availableToday = availableInt,
        targetAmount = targetAmount,
        savedSoFar = uiState.totalSavedActive,
        totalTargetDays = targetDays,
        completedDaysCount = uiState.completedDaysCount,
      )
    }

  var saveAmountText by remember { mutableStateOf(suggestion.suggestedAmount.toString()) }
  var userEditedSaveAmount by remember { mutableStateOf(false) }

  LaunchedEffect(suggestion.suggestedAmount) {
    if (!userEditedSaveAmount) {
      saveAmountText = suggestion.suggestedAmount.toString()
    }
  }

  val saveAmountInt = (saveAmountText.toIntOrNull() ?: 0).coerceIn(0, availableInt.coerceAtLeast(0))
  val remainingCashAfterSave = (availableInt - saveAmountInt).coerceAtLeast(0)
  var noteText by remember { mutableStateOf("") }

  val canMark365Box =
    is365Challenge &&
      saveAmountInt in 1..365 &&
      !uiState.active365CompletedNumbers.containsKey(saveAmountInt)
  var mark365Box by remember(saveAmountInt, canMark365Box) { mutableStateOf(canMark365Box) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp)
          .padding(bottom = 20.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.dailyAssistantTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = strings.confirmBoxCancel)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = strings.dailyPrompt,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(modifier = Modifier.height(12.dp))

      val quickAmounts = listOf(10, 20, 50, 100, 200, 500)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        quickAmounts.forEach { amt ->
          FilterChip(
            selected = availableText == amt.toString(),
            onClick = {
              availableText = amt.toString()
              userEditedSaveAmount = false
            },
            label = { Text("৳$amt", fontWeight = FontWeight.Bold) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
              ),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = availableText,
        onValueChange = { input ->
          if (input.all { it.isDigit() }) {
            availableText = input
            userEditedSaveAmount = false
          }
        },
        label = { Text(strings.availableLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("assistant_available_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Smart Suggestion Card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = strings.suggestedSavingsLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.todayAvailable,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "৳$availableInt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = if (isBn) "প্রস্তাবিত সঞ্চয়" else "Suggested Save",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "৳${suggestion.suggestedAmount}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = strings.remainingCashLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "৳$remainingCashAfterSave",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GoldAccent,
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = if (isBn) suggestion.adviceBn else suggestion.adviceEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = saveAmountText,
        onValueChange = { input ->
          if (input.all { it.isDigit() }) {
            userEditedSaveAmount = true
            saveAmountText = input
          }
        },
        label = { Text(strings.customAmountLabel) },
        supportingText = {
          Text(
            if (isBn) "সর্বোচ্চ ৳$availableInt পর্যন্ত সেভ করা যাবে (জরুরি খরচ রেখে দিন)"
            else "Up to ৳$availableInt available today"
          )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("assistant_save_input"),
      )

      if (canMark365Box) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(checked = mark365Box, onCheckedChange = { mark365Box = it })
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (isBn) "৩৬৫-দিনের চ্যালেঞ্জের #$saveAmountInt নম্বর বক্সটিও সম্পন্ন করুন"
              else "Also mark 365-Day Challenge box #$saveAmountInt as completed",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = noteText,
        onValueChange = { noteText = it },
        label = { Text(strings.noteOptionalLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("assistant_note_input"),
      )

      Spacer(modifier = Modifier.height(18.dp))

      Button(
        onClick = {
          onConfirmSave(
            availableInt,
            saveAmountInt,
            suggestion.suggestedAmount,
            noteText,
            if (canMark365Box && mark365Box) saveAmountInt else null,
          )
          onDismiss()
        },
        enabled = saveAmountInt > 0,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("assistant_confirm_btn"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "${strings.confirmSaveBtn} (৳$saveAmountInt)",
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedButton(
        onClick = {
          onConfirmSave(availableInt, 0, suggestion.suggestedAmount, "", null)
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("assistant_skip_btn"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Savings, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.skipTodayBtn)
      }
    }
  }
}
