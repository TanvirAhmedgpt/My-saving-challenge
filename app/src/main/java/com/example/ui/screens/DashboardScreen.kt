package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cloud.DeveloperConstants
import com.example.data.local.TransactionEntity
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.ChallengeStatus
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.ui.components.AnimatedSavingsRing
import com.example.ui.components.GlassFintechCard
import com.example.ui.components.MonthlySavingsLineChart
import com.example.ui.components.TanvirTopHeader
import com.example.ui.components.WeeklySavingsBarChart
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onOpenDailyAssistant: () -> Unit,
  onDismissReminder: () -> Unit,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  onSwitchChallenge: (Long) -> Unit,
  onNavigateToHistory: () -> Unit,
  onNavigateTo365: () -> Unit,
  onOpenAiFriend: () -> Unit,
  liveGreetingText: String,
  isGreetingStreaming: Boolean,
  availableBalanceNow: Int = 0,
  todayIncome: Int = 0,
  todayExpense: Int = 0,
  budgetAlertCount: Int = 0,
  onOpenFinanceTab: () -> Unit = {},
  onQuickAddIncome: () -> Unit = {},
  onQuickAddExpense: () -> Unit = {},
  onOpenWithdrawalAdvisor: () -> Unit = {},
  userDisplayName: String = uiState.settings.userName,
  userPhotoBase64: String = "",
  userPhotoUrl: String = "",
  isDeveloperAccount: Boolean = false,
  developerBroadcastMessage: String? = null,
  onOpenSettings: () -> Unit = {},
  onOpenDeveloperSupport: () -> Unit = {},
) {
  val lang = uiState.settings.language
  val isBn = lang == AppLanguage.BN
  val activeChallenge = uiState.activeChallenge
  val targetAmount = activeChallenge?.targetAmount ?: SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL
  val isPaused = activeChallenge?.statusId == ChallengeStatus.PAUSED.id

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        TanvirTopHeader(
          strings = strings,
          language = lang,
          isDarkTheme = uiState.settings.isDarkTheme,
          streakDays = uiState.streakDays,
          onToggleLanguage = onToggleLanguage,
          onToggleTheme = onToggleTheme,
          userDisplayName = userDisplayName,
          userPhotoBase64 = userPhotoBase64,
          userPhotoUrl = userPhotoUrl,
          onAvatarClick = onOpenSettings,
        )
      }

      if (!developerBroadcastMessage.isNullOrBlank()) {
        item {
          Surface(
            onClick = onOpenDeveloperSupport,
            shape = RoundedCornerShape(16.dp),
            color = GoldAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("developer_broadcast_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Image(
                painter = painterResource(id = R.drawable.tanvir_avatar),
                contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(34.dp).clip(CircleShape),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "ডেভেলপারের বার্তা • ${DeveloperConstants.DEVELOPER_NAME_BN}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    Icons.Filled.Verified,
                    contentDescription = null,
                    tint = SkyInfo,
                    modifier = Modifier.size(13.dp),
                  )
                }
                Text(
                  text = developerBroadcastMessage,
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Role-aware AI Card: Developer Mohammad Tanvir Ahmed for regular users, "আমার সঞ্চয় বন্ধু" for developer
      item {
        Surface(
          onClick = onOpenAiFriend,
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth().testTag("dashboard_ai_friend_card"),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(CircleShape)
                      .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                      .padding(if (!isDeveloperAccount) 2.dp else 0.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  if (!isDeveloperAccount) {
                    Image(
                      painter = painterResource(id = R.drawable.tanvir_avatar),
                      contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(40.dp).clip(CircleShape),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Filled.AutoAwesome,
                      contentDescription = "আমার সঞ্চয় বন্ধু",
                      tint = Color.White,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text =
                        if (!isDeveloperAccount) DeveloperConstants.DEVELOPER_NAME_BN
                        else "আমার সঞ্চয় বন্ধু • AI",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onBackground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (!isDeveloperAccount) {
                      Spacer(modifier = Modifier.width(4.dp))
                      Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified Developer",
                        tint = SkyInfo,
                        modifier = Modifier.size(15.dp),
                      )
                    }
                  }
                  Text(
                    text =
                      if (isGreetingStreaming) {
                        if (!isDeveloperAccount) "ডেভেলপার AI • লিখছেন..."
                        else if (isBn) "Auto AI • কথা বলছে..." else "Auto AI • Speaking..."
                      } else {
                        if (!isDeveloperAccount) "ডেভেলপার AI মেন্টর • Auto"
                        else if (isBn) "Auto Smart Mode • আপনার সঞ্চয় সঙ্গী" else "Auto Smart Mode • AI Companion"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldPrimary,
              ) {
                Text(
                  text = if (isBn) "কথা বলুন" else "Chat Now",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = liveGreetingText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      // Live Cashflow Summary (Available Balance = Opening + Income - Expense - Confirmed Savings)
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = if (isBn) "প্রকৃত অবশিষ্ট ব্যালেন্স" else "Available Balance",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "৳$availableBalanceNow",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (availableBalanceNow >= 0) EmeraldBright else com.example.ui.theme.CoralError,
                )
              }
              TextButton(onClick = onOpenFinanceTab) {
                Text(
                  text =
                    if (budgetAlertCount > 0) {
                      if (isBn) "রিপোর্ট ($budgetAlertCount সতর্কতা)" else "Reports ($budgetAlertCount alert)"
                    } else {
                      if (isBn) "রিপোর্ট দেখুন" else "View Reports"
                    },
                  fontWeight = FontWeight.Bold,
                  color = if (budgetAlertCount > 0) GoldAccent else MaterialTheme.colorScheme.primary,
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                onClick = onQuickAddIncome,
                shape = RoundedCornerShape(12.dp),
                color = EmeraldPrimary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                  Text(
                    text = if (isBn) "+ আজকের আয়" else "+ Income",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "৳$todayIncome",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              Surface(
                onClick = onQuickAddExpense,
                shape = RoundedCornerShape(12.dp),
                color = com.example.ui.theme.CoralError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, com.example.ui.theme.CoralError.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                  Text(
                    text = if (isBn) "− আজকের খরচ" else "− Expense",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.CoralError,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "৳$todayExpense",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }

      if (uiState.showInAppReminder) {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(26.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.reminderBannerTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = uiState.settings.customReminderMessage,
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                  onClick = onOpenDailyAssistant,
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                  Text(strings.reminderBannerAction, fontWeight = FontWeight.Bold)
                }
              }
              IconButton(onClick = onDismissReminder) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss")
              }
            }
          }
        }
      }

      if (uiState.challenges.size > 1) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            uiState.challenges.forEach { challenge ->
              val selected = challenge.id == activeChallenge?.id
              FilterChip(
                selected = selected,
                onClick = { onSwitchChallenge(challenge.id) },
                label = {
                  Text(
                    text = challenge.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
              )
            }
          }
        }
      }

      // Main Hero Savings Ring Card
      item {
        GlassFintechCard(highlighted = true) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = activeChallenge?.title ?: strings.appName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    activeChallenge?.let {
                      AppStrings.methodLabel(SavingsMethod.fromId(it.methodId), lang)
                    } ?: "",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Surface(
                shape = RoundedCornerShape(50),
                color =
                  if (isPaused) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.primaryContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (isPaused) {
                    Icon(
                      Icons.Filled.PauseCircle,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                      tint = GoldAccent,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                  }
                  Text(
                    text =
                      when (activeChallenge?.statusId) {
                        ChallengeStatus.PAUSED.id -> strings.pausedBadge
                        ChallengeStatus.COMPLETED.id -> strings.completedBadge
                        else -> strings.activeBadge
                      },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              AnimatedSavingsRing(
                progressPercent = uiState.progressPercent,
                savedAmount = uiState.totalSavedActive,
                language = lang,
                size = 138.dp,
              )
              Spacer(modifier = Modifier.width(16.dp))
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                MetricLine(
                  label = strings.totalSavings,
                  value = SmartSavingsEngine.formatTaka(uiState.totalSavedActive, lang),
                  valueColor = EmeraldBright,
                )
                MetricLine(
                  label = strings.targetAmount,
                  value = SmartSavingsEngine.formatTaka(targetAmount, lang),
                  valueColor = MaterialTheme.colorScheme.onSurface,
                )
                MetricLine(
                  label = strings.remainingAmount,
                  value = SmartSavingsEngine.formatTaka(uiState.remainingAmount, lang),
                  valueColor = GoldAccent,
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            ) {
              Text(
                text = uiState.motivationalMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onOpenDailyAssistant,
                enabled = !isPaused,
                modifier = Modifier.weight(1f).height(52.dp).testTag("open_daily_assistant_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
              ) {
                Icon(Icons.Filled.Savings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.dailyAssistantBtn, fontWeight = FontWeight.Bold)
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.material3.OutlinedButton(
              onClick = onOpenWithdrawalAdvisor,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_withdrawal_advisor_btn"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
            ) {
              Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (isBn) "সঞ্চয় থেকে টাকা তুলবেন? AI পরামর্শ নিন"
                  else "Need to Withdraw? Ask AI Advisor",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (uiState.totalWithdrawnActive > 0) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  if (isBn) "মোট নিশ্চিত উত্তোলন: ৳${uiState.totalWithdrawnActive}"
                  else "Total confirmed withdrawals: ৳${uiState.totalWithdrawnActive}",
                style = MaterialTheme.typography.labelSmall,
                color = com.example.ui.theme.CoralError,
              )
            }
            if (isPaused) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  if (isBn) "এই চ্যালেঞ্জটি বর্তমানে Paused আছে — Planner থেকে Resume করুন।"
                  else "This challenge is currently paused. Resume it from Planner.",
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
              )
            }
          }
        }
      }

      // Today & Days 2x2 Snapshot Grid
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StatMiniCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.AccountBalanceWallet,
            iconTint = SkyInfo,
            label = strings.todayAvailable,
            value = SmartSavingsEngine.formatTaka(uiState.todayAvailable, lang),
            onClick = onOpenDailyAssistant,
          )
          StatMiniCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.CheckCircle,
            iconTint = EmeraldBright,
            label = strings.todaySaved,
            value = SmartSavingsEngine.formatTaka(uiState.todaySaved, lang),
            onClick = onOpenDailyAssistant,
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StatMiniCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.CalendarToday,
            iconTint = EmeraldPrimary,
            label = strings.completedDays,
            value =
              if (isBn) "${uiState.completedDaysCount} দিন" else "${uiState.completedDaysCount} days",
            onClick = onNavigateTo365,
          )
          StatMiniCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Schedule,
            iconTint = GoldAccent,
            label = strings.remainingDays,
            value =
              if (isBn) "${uiState.remainingDaysCount} দিন" else "${uiState.remainingDaysCount} days",
            onClick = onNavigateTo365,
          )
        }
      }

      // Weekly Savings Chart
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.TrendingUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.weeklyChartTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(modifier = Modifier.height(14.dp))
            WeeklySavingsBarChart(points = uiState.weeklyChart)
          }
        }
      }

      // Monthly Savings Chart
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = strings.monthlyChartTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            MonthlySavingsLineChart(points = uiState.monthlyChart)
          }
        }
      }

      // Recent Transactions Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.recentTransactionsTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          TextButton(onClick = onNavigateToHistory) {
            Text(strings.seeAll)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      val recent = uiState.allTransactions.take(4)
      if (recent.isEmpty()) {
        item {
          GlassFintechCard {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                Icons.Filled.Savings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = strings.noTransactionsYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(recent, key = { it.id }) { tx ->
          RecentTransactionRow(tx = tx, lang = lang)
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun MetricLine(label: String, value: String, valueColor: Color) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}

@Composable
private fun StatMiniCard(
  modifier: Modifier = Modifier,
  icon: ImageVector,
  iconTint: Color,
  label: String,
  value: String,
  onClick: () -> Unit,
) {
  GlassFintechCard(modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)) {
    Column(modifier = Modifier.padding(14.dp)) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(iconTint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun RecentTransactionRow(tx: TransactionEntity, lang: AppLanguage) {
  val dateFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
  GlassFintechCard {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(listOf(EmeraldPrimary.copy(alpha = 0.25f), GoldAccent.copy(alpha = 0.2f)))
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "৳",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = EmeraldBright,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text =
              tx.note.ifBlank {
                AppStrings.methodLabel(SavingsMethod.fromId(tx.methodId), lang)
              },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = dateFmt.format(Date(tx.timestamp)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Text(
        text = "+${SmartSavingsEngine.formatTaka(tx.amount, lang)}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = EmeraldBright,
      )
    }
  }
}
