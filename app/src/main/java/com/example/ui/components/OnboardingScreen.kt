package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onComplete: (
    goalTitle: String,
    targetAmount: Int,
    targetDays: Int,
    reminderHour: Int,
    reminderMinute: Int,
    method: SavingsMethod,
  ) -> Unit,
) {
  var step by remember { mutableIntStateOf(0) }
  var goalTitle by remember { mutableStateOf("স্বপ্নের সেভিংস ফান্ড") }
  var selectedMethod by remember { mutableStateOf(SavingsMethod.CHALLENGE_365) }
  var targetAmountText by remember {
    mutableStateOf(SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL.toString())
  }
  var targetDaysText by remember { mutableStateOf("365") }
  val reminderHour = com.example.notifications.NotificationHelper.DEFAULT_DAILY_REMINDER_HOUR
  val reminderMinute = com.example.notifications.NotificationHelper.DEFAULT_DAILY_REMINDER_MINUTE

  val isBn = language == AppLanguage.BN
  val goalPresets =
    if (isBn)
      listOf("ইমার্জেন্সি ফান্ড", "স্বপ্নের বাইক/ল্যাপটপ", "বিজনেস পুঁজি", "ভ্রমণ ফান্ড", "ভবিষ্যৎ সঞ্চয়")
    else listOf("Emergency Fund", "Dream Gadget/Bike", "Business Capital", "Travel Fund", "Future Vault")

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.surface,
              MaterialTheme.colorScheme.background,
            )
          )
        ),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 600.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "My Savings Challenge",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            onClick = onToggleLanguage,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.testTag("onboarding_lang_toggle"),
          ) {
            Text(
              text = if (isBn) "বাংলা / EN" else "EN / বাং",
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Universal Welcome Hero Card
        GlassFintechCard(highlighted = true) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent))),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Savings,
                contentDescription = "My Savings Challenge",
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text =
                  if (isBn) "স্বাগতম! My Savings Challenge-এ"
                  else "Welcome to My Savings Challenge!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (isBn)
                    "চলুন মাত্র ৪টি সহজ প্রশ্নে আপনার পার্সোনাল সেভিংস প্ল্যান সেট করি।"
                  else "Let's personalize your daily savings challenge in 4 quick steps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        LinearProgressIndicator(
          progress = { (step + 1) / 4f },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isBn) "ধাপ ${step + 1} / ৪" else "Step ${step + 1} of 4",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
          GlassFintechCard {
            Column(modifier = Modifier.padding(18.dp)) {
              when (currentStep) {
                0 -> {
                  Text(
                    text =
                      if (isBn) "১. আপনার সঞ্চয়ের লক্ষ্য কী? (Savings Goal)"
                      else "1. What is your savings goal?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedTextField(
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    label = {
                      Text(if (isBn) "লক্ষ্যের নাম লিখুন" else "Goal Name")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_goal_input"),
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    goalPresets.forEach { preset ->
                      FilterChip(
                        selected = goalTitle == preset,
                        onClick = { goalTitle = preset },
                        label = { Text(preset) },
                      )
                    }
                  }
                }

                1 -> {
                  Text(
                    text =
                      if (isBn) "২. কোন Savings Method পছন্দ করেন?"
                      else "2. What is your preferred savings method?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  SavingsMethod.entries.forEach { method ->
                    val selected = selectedMethod == method
                    Surface(
                      modifier =
                        Modifier.fillMaxWidth()
                          .padding(vertical = 5.dp)
                          .clip(RoundedCornerShape(14.dp))
                          .clickable {
                            selectedMethod = method
                            if (method == SavingsMethod.CHALLENGE_365) {
                              targetAmountText =
                                SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL.toString()
                              targetDaysText = "365"
                            }
                          },
                      shape = RoundedCornerShape(14.dp),
                      color =
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                      border =
                        BorderStroke(
                          1.5.dp,
                          if (selected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        ),
                    ) {
                      Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = AppStrings.methodLabel(method, language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                          )
                          val desc =
                            when (method) {
                              SavingsMethod.CHALLENGE_365 ->
                                if (isBn) "৳১ থেকে ৳৩৬৫ — সর্বোচ্চ মোট ৳৬৬,৭৯৫"
                                else "৳1 to ৳365 boxes — Max total ৳66,795"
                              SavingsMethod.DAILY_FIXED ->
                                if (isBn) "প্রতিদিন একটি নির্দিষ্ট পরিমাণ সেভ করুন"
                                else "Save a steady fixed amount every day"
                              SavingsMethod.FLEXIBLE_DAILY ->
                                if (isBn) "হাতে থাকা টাকা অনুযায়ী স্মার্ট সাজেশন"
                                else "Smart daily amount based on cash in hand"
                              SavingsMethod.CUSTOM_TARGET ->
                                if (isBn) "নিজের পছন্দমতো টার্গেট ও সময়সীমা"
                                else "Your own custom target and duration"
                            }
                          Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (selected) {
                          Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                      }
                    }
                  }
                }

                2 -> {
                  Text(
                    text =
                      if (isBn) "৩. মোট কত টাকা জমাতে চান? (৳)"
                      else "3. How much money do you want to save in total?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedTextField(
                    value = targetAmountText,
                    onValueChange = { value ->
                      if (value.all { it.isDigit() }) targetAmountText = value
                    },
                    label = { Text(if (isBn) "টার্গেট অ্যামাউন্ট (৳)" else "Total Target (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_target_input"),
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    listOf(10000, 25000, 50000, 66795, 100000).forEach { amt ->
                      FilterChip(
                        selected = targetAmountText == amt.toString(),
                        onClick = { targetAmountText = amt.toString() },
                        label = { Text("৳$amt") },
                      )
                    }
                  }
                }

                3 -> {
                  Text(
                    text =
                      if (isBn) "৪. কত দিন ধরে জমাতে চান?"
                      else "4. How many days do you want to save?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedTextField(
                    value = targetDaysText,
                    onValueChange = { value ->
                      if (value.all { it.isDigit() }) targetDaysText = value
                    },
                    label = { Text(if (isBn) "মোট দিন সংখ্যা" else "Total Days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_days_input"),
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    listOf(30, 90, 180, 365).forEach { d ->
                      FilterChip(
                        selected = targetDaysText == d.toString(),
                        onClick = { targetDaysText = d.toString() },
                        label = { Text(if (isBn) "$d দিন" else "$d days") },
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(14.dp))
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp),
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Text(
                        text =
                          if (isBn)
                            "রিমাইন্ডার সম্পূর্ণ অটো — আলাদা করে সময় সিলেক্ট করতে হবে না, AI নিজেই সময়মতো আপনাকে নোটিফিকেশন পাঠাবে।"
                          else
                            "Reminders are fully automatic — no need to pick a time; AI notifies you automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (step > 0) {
          OutlinedButton(
            onClick = { step-- },
            modifier = Modifier.weight(1f).height(52.dp).testTag("onboarding_back_btn"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isBn) "পেছনে" else "Back")
          }
        }
        Button(
          onClick = {
            if (step < 3) {
              step++
            } else {
              val amt =
                targetAmountText.toIntOrNull()?.coerceAtLeast(100)
                  ?: SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
              val days = targetDaysText.toIntOrNull()?.coerceAtLeast(1) ?: 365
              onComplete(goalTitle, amt, days, reminderHour, reminderMinute, selectedMethod)
            }
          },
          modifier = Modifier.weight(1.4f).height(52.dp).testTag("onboarding_next_btn"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          if (step < 3) {
            Text(if (isBn) "পরবর্তী ধাপ" else "Continue", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
          } else {
            Icon(Icons.Filled.Savings, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (isBn) "চ্যালেঞ্জ শুরু করুন!" else "Start My Challenge!",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
