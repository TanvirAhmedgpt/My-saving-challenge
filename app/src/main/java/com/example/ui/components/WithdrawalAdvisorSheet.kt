package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.WithdrawalAiAnalysis
import com.example.domain.WithdrawalClassification
import com.example.domain.WithdrawalImpactCalculator
import com.example.domain.WithdrawalImpactResult
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

private enum class WithdrawalStep {
  AMOUNT,
  REASON,
  AI_ANALYSIS,
  CONFIRMATION,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WithdrawalAdvisorSheet(
  currentSavingsBalance: Int,
  targetAmount: Int,
  remainingDays: Int,
  onRequestAiAnalysis: (
    requestedAmount: Int,
    reason: String,
    extraContext: String,
    impact: WithdrawalImpactResult,
    onResult: (Result<WithdrawalAiAnalysis>) -> Unit,
  ) -> Unit,
  onConfirmWithdrawal: (
    amount: Int,
    reason: String,
    classificationId: String,
    aiRecommendation: String,
    userConfirmationStatus: String,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var step by remember { mutableStateOf(WithdrawalStep.AMOUNT) }
  var amountText by remember { mutableStateOf("") }
  var selectedAmount by remember { mutableIntStateOf(0) }
  var reasonText by remember { mutableStateOf("") }
  var extraContextText by remember { mutableStateOf("") }
  var isAnalyzing by remember { mutableStateOf(false) }
  var analysisError by remember { mutableStateOf<String?>(null) }
  var aiAnalysis by remember { mutableStateOf<WithdrawalAiAnalysis?>(null) }
  var decisionStatus by remember { mutableStateOf("confirmed_after_ai") }

  val voiceLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
          if (step == WithdrawalStep.REASON) {
            reasonText = if (reasonText.isBlank()) spoken else "$reasonText $spoken"
          } else if (step == WithdrawalStep.AI_ANALYSIS) {
            extraContextText =
              if (extraContextText.isBlank()) spoken else "$extraContextText $spoken"
          }
        }
      }
    }

  fun launchBengaliVoiceInput() {
    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        putExtra(RecognizerIntent.EXTRA_PROMPT, "বাংলায় কারণ বলুন…")
      }
    runCatching { voiceLauncher.launch(intent) }.onFailure {
      Toast.makeText(
        context,
        "এই ডিভাইসে ভয়েস ইনপুট চালু করা যায়নি — দয়া করে লিখে জানান।",
        Toast.LENGTH_SHORT,
      )
        .show()
    }
  }

  val parsedAmount = amountText.filter { it.isDigit() }.toIntOrNull() ?: 0
  val impact =
    remember(selectedAmount, currentSavingsBalance, targetAmount, remainingDays) {
      WithdrawalImpactCalculator.calculateImpact(
        currentSavingsBalance = currentSavingsBalance,
        requestedAmount = selectedAmount,
        targetAmount = targetAmount,
        remainingDays = remainingDays,
      )
    }

  fun runAnalysis(amountToAnalyze: Int, extra: String) {
    selectedAmount = amountToAnalyze.coerceIn(1, currentSavingsBalance.coerceAtLeast(1))
    val calcImpact =
      WithdrawalImpactCalculator.calculateImpact(
        currentSavingsBalance = currentSavingsBalance,
        requestedAmount = selectedAmount,
        targetAmount = targetAmount,
        remainingDays = remainingDays,
      )
    isAnalyzing = true
    analysisError = null
    step = WithdrawalStep.AI_ANALYSIS
    onRequestAiAnalysis(selectedAmount, reasonText.trim(), extra.trim(), calcImpact) { result ->
      isAnalyzing = false
      result
        .onSuccess { analysis ->
          aiAnalysis = analysis
          analysisError = null
        }
        .onFailure { err ->
          analysisError =
            "দুঃখিত স্যার, এই মুহূর্তে AI বিশ্লেষণ করা যাচ্ছে না (${err.localizedMessage?.take(50) ?: "সংযোগ সমস্যা"})। তবুও নিচের হিসাব দেখে আপনি নিজের সিদ্ধান্ত নিতে পারবেন।"
        }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 24.dp)
          .widthIn(max = 560.dp)
          .testTag("withdrawal_advisor_dialog"),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (step != WithdrawalStep.AMOUNT) {
              IconButton(
                onClick = {
                  step =
                    when (step) {
                      WithdrawalStep.REASON -> WithdrawalStep.AMOUNT
                      WithdrawalStep.AI_ANALYSIS -> WithdrawalStep.REASON
                      WithdrawalStep.CONFIRMATION -> WithdrawalStep.AI_ANALYSIS
                      WithdrawalStep.AMOUNT -> WithdrawalStep.AMOUNT
                    }
                },
                modifier = Modifier.testTag("withdrawal_back_btn"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে")
              }
            } else {
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .background(EmeraldPrimary.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Rounded.Shield,
                  contentDescription = null,
                  tint = EmeraldPrimary,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(Modifier.width(10.dp))
            }
            Column {
              Text(
                "AI Savings Withdrawal Advisor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                "স্বয়ংক্রিয়ভাবে কখনো টাকা তোলা হবে না",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("withdrawal_close_btn")) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
          }
        }

        // Balance pill
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Rounded.Savings,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                "বর্তমান নিট সঞ্চয়",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              "৳$currentSavingsBalance",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = EmeraldPrimary,
            )
          }
        }

        when (step) {
          WithdrawalStep.AMOUNT -> {
            if (currentSavingsBalance <= 0) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = GoldAccent.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.Info, contentDescription = null, tint = GoldAccent)
                  Spacer(Modifier.width(10.dp))
                  Text(
                    "স্যার, আপনার বর্তমান সঞ্চয়ে কোনো ব্যালেন্স নেই। আগে কিছু টাকা জমা হলে প্রয়োজনে উত্তোলন পরামর্শ নিতে পারবেন।",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
              OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
              ) {
                Text("ঠিক আছে")
              }
            } else {
              Text(
                "স্যার, আপনি সঞ্চয় থেকে কত টাকা তুলতে চাচ্ছেন?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )

              val quickAmounts =
                listOf(100, 200, 500, 1000, 2000).filter { it <= currentSavingsBalance }
              if (quickAmounts.isNotEmpty()) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  quickAmounts.forEach { amt ->
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color =
                        if (parsedAmount == amt) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                      modifier =
                        Modifier.heightIn(min = 48.dp).clickable { amountText = amt.toString() },
                    ) {
                      Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp),
                      ) {
                        Text(
                          "৳$amt",
                          fontWeight = FontWeight.SemiBold,
                          color =
                            if (parsedAmount == amt) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                }
              }

              OutlinedTextField(
                value = amountText,
                onValueChange = { value -> amountText = value.filter { it.isDigit() } },
                label = { Text("উত্তোলনের পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = parsedAmount > currentSavingsBalance,
                supportingText = {
                  if (parsedAmount > currentSavingsBalance) {
                    Text("বর্তমান সঞ্চয় (৳$currentSavingsBalance) এর বেশি তোলা যাবে না।")
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("withdrawal_amount_input"),
              )

              Button(
                onClick = {
                  selectedAmount = parsedAmount
                  step = WithdrawalStep.REASON
                },
                enabled = parsedAmount in 1..currentSavingsBalance,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("withdrawal_next_reason_btn"),
              ) {
                Text("পরবর্তী ধাপ")
              }
            }
          }

          WithdrawalStep.REASON -> {
            Text(
              "কী কারণে টাকা তুলতে চাচ্ছেন? আমাকে একটু খুলে বলুন।",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              "উত্তোলনের পরিমাণ: ৳$selectedAmount • আপনি চাইলে লিখে বা বাংলায় বলে জানাতে পারেন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val reasonHints =
              listOf("চিকিৎসা / জরুরি প্রয়োজন", "পরিবারের জরুরি খরচ", "প্রয়োজনীয় কেনাকাটা", "ভ্রমণ / শখ")
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              reasonHints.forEach { hint ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.heightIn(min = 48.dp).clickable { reasonText = hint },
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                  ) {
                    Text(hint, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }

            OutlinedTextField(
              value = reasonText,
              onValueChange = { reasonText = it },
              label = { Text("উত্তোলনের কারণ") },
              minLines = 3,
              maxLines = 5,
              trailingIcon = {
                IconButton(
                  onClick = ::launchBengaliVoiceInput,
                  modifier = Modifier.testTag("withdrawal_voice_btn"),
                ) {
                  Icon(
                    Icons.Rounded.Mic,
                    contentDescription = "বাংলায় ভয়েস ইনপুট",
                    tint = EmeraldPrimary,
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("withdrawal_reason_input"),
            )

            Button(
              onClick = { runAnalysis(selectedAmount, extraContextText) },
              enabled = reasonText.trim().isNotEmpty(),
              modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("withdrawal_analyze_btn"),
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("AI বিশ্লেষণ ও পরামর্শ নিন")
            }
          }

          WithdrawalStep.AI_ANALYSIS -> {
            if (isAnalyzing) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(color = EmeraldPrimary)
                Text(
                  "স্যার, আপনার সঞ্চয় লক্ষ্য ও পরিস্থিতি বুঝে পরামর্শ তৈরি করছি…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            } else {
              val analysis = aiAnalysis
              if (analysis != null) {
                val (badgeColor, badgeIcon) =
                  when (analysis.classification) {
                    WithdrawalClassification.ESSENTIAL -> EmeraldPrimary to Icons.Rounded.CheckCircle
                    WithdrawalClassification.IMPORTANT_NON_URGENT ->
                      GoldAccent to Icons.Rounded.Info
                    WithdrawalClassification.OPTIONAL -> CoralError to Icons.Rounded.WarningAmber
                  }

                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = badgeColor.copy(alpha = 0.14f),
                  border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(badgeIcon, contentDescription = null, tint = badgeColor)
                      Spacer(Modifier.width(8.dp))
                      Text(
                        analysis.classification.labelBn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                      )
                    }
                    Text(
                      analysis.adviceMessageBn,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      analysis.followUpQuestionBn,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }

                if (analysis.alternativesBn.isNotEmpty()) {
                  Text(
                    "বিকল্প ও পরামর্শ",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  analysis.alternativesBn.forEach { alt ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.Top,
                    ) {
                      Text("• ", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                      Text(alt, style = MaterialTheme.typography.bodySmall)
                    }
                  }
                }

                if (analysis.suggestedPartialAmount in 1 until selectedAmount) {
                  OutlinedButton(
                    onClick = {
                      selectedAmount = analysis.suggestedPartialAmount
                      amountText = selectedAmount.toString()
                      decisionStatus = "accepted_partial_suggestion"
                      step = WithdrawalStep.CONFIRMATION
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("withdrawal_partial_btn"),
                  ) {
                    Text("কমিয়ে ৳${analysis.suggestedPartialAmount} উত্তোলনের হিসাব দেখুন")
                  }
                }
              }

              if (analysisError != null) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = CoralError.copy(alpha = 0.12f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    analysisError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }

              // Extra context re-analysis
              OutlinedTextField(
                value = extraContextText,
                onValueChange = { extraContextText = it },
                label = { Text("আরও কিছু জানাতে চান? (ঐচ্ছিক)") },
                trailingIcon = {
                  IconButton(onClick = ::launchBengaliVoiceInput) {
                    Icon(Icons.Rounded.Mic, contentDescription = "ভয়েস ইনপুট", tint = EmeraldPrimary)
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              )

              TextButton(
                onClick = { runAnalysis(selectedAmount, extraContextText) },
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("আবার বিশ্লেষণ করুন")
              }

              HorizontalDivider()

              // Full user control buttons
              Button(
                onClick = {
                  decisionStatus =
                    if (analysis != null) "accepted_ai_advice" else "proceeded_own_decision"
                  step = WithdrawalStep.CONFIRMATION
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("withdrawal_to_confirm_btn"),
              ) {
                Text("চূড়ান্ত নিশ্চিতকরণ পাতায় যান (৳$selectedAmount)")
              }
              OutlinedButton(
                onClick = {
                  decisionStatus = "proceeded_own_decision"
                  step = WithdrawalStep.CONFIRMATION
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
              ) {
                Text("নিজের সিদ্ধান্তে এগিয়ে যান")
              }
              TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("withdrawal_keep_savings_btn"),
              ) {
                Text("বাতিল করুন — সঞ্চয় নিরাপদ থাকুক", color = EmeraldPrimary)
              }
            }
          }

          WithdrawalStep.CONFIRMATION -> {
            Text(
              "উত্তোলনের চূড়ান্ত নিশ্চিতকরণ",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              "নিচের হিসাব যাচাই করে আপনি নিশ্চিত করলেই কেবল সঞ্চয় থেকে টাকা কমানো হবে। আপনার মূল লক্ষ্য পরিবর্তন করা হবে না।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                SummaryRow("বর্তমান সঞ্চয়", "৳${impact.currentSavingsBalance}")
                SummaryRow("উত্তোলনের পরিমাণ", "- ৳${impact.requestedAmount}", CoralError)
                HorizontalDivider()
                SummaryRow("উত্তোলনের পর অবশিষ্ট সঞ্চয়", "৳${impact.remainingBalanceAfter}", EmeraldPrimary)
                SummaryRow("নতুন অবশিষ্ট লক্ষ্য", "৳${impact.newRemainingTarget}")
                SummaryRow(
                  "লক্ষ্য পূরণের সম্ভাব্য তারিখ",
                  impact.estimatedCompletionDateFormatted,
                )
                SummaryRow(
                  "দৈনিক অতিরিক্ত প্রয়োজন",
                  "৳${impact.extraDailyNeeded}/দিন (মোট ৳${impact.newDailyNeeded})",
                  GoldAccent,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  "পুনরুদ্ধার পরিকল্পনা (Recovery Plan)",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                Text(impact.recoveryPlanBn, style = MaterialTheme.typography.bodySmall)
                aiAnalysis?.let { analysis ->
                  Spacer(Modifier.height(4.dp))
                  Text(
                    "AI পরামর্শ (${analysis.classification.labelBn}): ${analysis.adviceMessageBn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Button(
              onClick = {
                onConfirmWithdrawal(
                  impact.requestedAmount,
                  reasonText.trim(),
                  aiAnalysis?.classification?.id ?: WithdrawalClassification.IMPORTANT_NON_URGENT.id,
                  aiAnalysis?.adviceMessageBn ?: impact.recoveryPlanBn,
                  decisionStatus,
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = CoralError),
              modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("withdrawal_final_confirm_btn"),
            ) {
              Text("হ্যাঁ, ৳${impact.requestedAmount} উত্তোলন নিশ্চিত করুন", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("withdrawal_final_cancel_btn"),
            ) {
              Text("বাতিল করুন")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryRow(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}
