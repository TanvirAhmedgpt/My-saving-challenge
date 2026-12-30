package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiPersonality
import com.example.cloud.CloudProfileUiState
import com.example.cloud.DeveloperConstants
import com.example.cloud.GoogleSignInButton
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.notifications.NotificationHelper
import com.example.ui.components.GlassFintechCard
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo
import com.example.ui.viewmodel.MainUiState
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  onSaveNotificationSettings: (enabled: Boolean, hour: Int, minute: Int, msg: String) -> Unit,
  onSendTestNotification: () -> Unit,
  onExportCsv: suspend () -> String,
  onExportBackupJson: suspend () -> String,
  onRestoreBackupJson: (String) -> Unit,
  onReopenOnboarding: () -> Unit,
  onResetChallenge: () -> Unit,
  onSelectAiPersonality: (AiPersonality) -> Unit,
  onOpenAiFriend: () -> Unit,
  onSaveDailyReportSettings: (enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _ -> },
  onSendTestDailyReport: () -> Unit = {},
  onSaveProactiveCompanionSettings: (
    morningEnabled: Boolean,
    morningHour: Int,
    morningMinute: Int,
    gentleFollowUpEnabled: Boolean,
    weeklyReviewEnabled: Boolean,
    monthlyReviewEnabled: Boolean,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSendTestGentleFollowUp: () -> Unit = {},
  cloudProfile: CloudProfileUiState = CloudProfileUiState(),
  onAuthSuccess: () -> Unit = {},
  onAuthError: (String) -> Unit = {},
  onSignOut: () -> Unit = {},
  onUploadAvatar: (Uri) -> Unit = {},
  onSetLocationLabel: (String) -> Unit = {},
  onDetectLocation: () -> Unit = {},
  onOpenDeveloperSupport: () -> Unit = {},
  onCheckForUpdates: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val settings = uiState.settings
  val lang = settings.language
  val isBn = lang == AppLanguage.BN

  var notifEnabled by remember(settings.notificationsEnabled) {
    mutableStateOf(settings.notificationsEnabled)
  }
  var hour by remember(settings.reminderHour) { mutableIntStateOf(settings.reminderHour) }
  var minute by remember(settings.reminderMinute) { mutableIntStateOf(settings.reminderMinute) }
  var customMsg by remember(settings.customReminderMessage) {
    mutableStateOf(settings.customReminderMessage)
  }
  var hasPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted || NotificationHelper.hasNotificationPermission(context)
    }

  val createBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
      uri ->
      if (uri != null) {
        scope.launch {
          val json = onExportBackupJson()
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          }
        }
      }
    }

  val restoreBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val content =
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
          if (!content.isNullOrBlank()) {
            onRestoreBackupJson(content)
          }
        }
      }
    }

  var showResetDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showLocationDialog by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onUploadAvatar(uri)
      }
    }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        onDetectLocation()
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      // User Profile & Cloud Sync Card (shows current user's own photo/initial!)
      item {
        GlassFintechCard(highlighted = true) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              UserAvatarImage(
                displayName = cloudProfile.effectiveDisplayName,
                photoBase64 = cloudProfile.effectivePhotoBase64,
                photoUrl = cloudProfile.effectivePhotoUrl,
                size = 64.dp,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = cloudProfile.effectiveDisplayName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (cloudProfile.isVerifiedDeveloper) "যাচাইকৃত ডেভেলপার • Admin"
                    else if (cloudProfile.currentUser != null) cloudProfile.currentUser.email.orEmpty()
                    else if (isBn) "অফলাইন প্রোফাইল" else "Local Profile",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldBright,
                )
                Text(
                  text =
                    if (isBn) "মোট সেভিংস (সকল চ্যালেঞ্জ): ৳${uiState.totalSavedAllChallenges}"
                    else "Lifetime Saved: ৳${uiState.totalSavedAllChallenges}",
                  style = MaterialTheme.typography.bodySmall,
                  color = GoldAccent,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                modifier = Modifier.weight(1f).testTag("pick_user_photo_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "ছবি যোগ করুন" else "Set Photo", maxLines = 1)
              }
              OutlinedButton(
                onClick = { showLocationDialog = true },
                modifier = Modifier.weight(1f).testTag("pick_user_location_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text =
                    cloudProfile.localLocationLabel.ifBlank {
                      if (isBn) "জেলা সেট" else "Location"
                    }.substringBefore(","),
                  maxLines = 1,
                )
              }
            }

            if (cloudProfile.currentUser == null) {
              GoogleSignInButton(
                label = if (isBn) "Google দিয়ে ক্লাউড সিঙ্ক করুন" else "Sign in with Google",
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError,
              )
            } else {
              OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("google_sign_out_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "Google সাইন-আউট করুন" else "Sign Out")
              }
            }
          }
        }
      }

      // Dedicated Developer Option, Support & Donation Card
      item {
        GlassFintechCard(
          modifier =
            Modifier.clip(RoundedCornerShape(22.dp))
              .clickable(onClick = onOpenDeveloperSupport)
              .testTag("open_developer_option_card")
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(52.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                  .padding(2.5.dp)
            ) {
              Image(
                painter = painterResource(id = R.drawable.tanvir_avatar),
                contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(47.dp).clip(CircleShape),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text =
                    if (cloudProfile.isVerifiedDeveloper) "ডেভেলপার ড্যাশবোর্ড ও সাপোর্ট"
                    else if (isBn) "ডেভেলপার পরিচিতি ও ডোনেশন"
                    else "Developer & Support",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  Icons.Filled.Verified,
                  contentDescription = null,
                  tint = SkyInfo,
                  modifier = Modifier.size(15.dp),
                )
              }
              Text(
                text =
                  if (cloudProfile.isVerifiedDeveloper) "লাইভ ইউজার সংখ্যা, ডিভাইস, অভিনন্দন ও ব্রডকাস্ট"
                  else "${DeveloperConstants.DEVELOPER_NAME_BN} • bKash/Nagad • WhatsApp • Facebook",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = GoldAccent)
          }
        }
      }

      // Unified Automatic AI Notifications Card (Zero Manual Selection Required)
      item {
        GlassFintechCard(highlighted = true) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  Icons.Filled.NotificationsActive,
                  contentDescription = null,
                  tint = GoldAccent,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isBn) "AI অটো নোটিফিকেশন" else "AI Auto Notifications",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              androidx.compose.material3.Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldPrimary.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f)),
              ) {
                Text(
                  text = if (isBn) "সর্বদা অটো চালু" else "ALWAYS AUTO",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldBright,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Text(
              text =
                if (isBn)
                  "আপনার আলাদা করে কোনো সময়, সুইচ বা মেসেজ সিলেক্ট করতে হবে না। AI নিজেই আপনার সঞ্চয় ও অভ্যাস বুঝে সময়মতো অটো নোটিফিকেশন পাঠাবে।"
                else
                  "No need to pick times, toggle switches, or write messages. AI automatically sends smart reminders tailored to your savings habit.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            androidx.compose.material3.Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = if (isBn) "• সকালের শুভেচ্ছা ও লক্ষ্য চেক-ইন (অটো)" else "• Morning greeting & goal check-in (Auto)",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = if (isBn) "• আজ সঞ্চয় না হলে যত্নশীল ফলো-আপ (অটো, দিনে সর্বোচ্চ ৩ বার)" else "• Gentle unopened follow-ups (Auto, max 3/day)",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = if (isBn) "• স্মার্ট দৈনিক সঞ্চয় রিমাইন্ডার ও রাতের আর্থিক রিপোর্ট (অটো)" else "• Smart daily reminder & nightly report (Auto)",
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = if (isBn) "• সাপ্তাহিক (শুক্রবার) ও মাসিক (১ তারিখ) AI পর্যালোচনা (অটো)" else "• Weekly (Friday) & monthly (1st) reviews (Auto)",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }

            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              Button(
                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.fillMaxWidth().testTag("grant_notif_permission_btn"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text(strings.grantPermissionBtn, fontWeight = FontWeight.Bold)
              }
            }

            OutlinedButton(
              onClick = onSendTestNotification,
              modifier = Modifier.fillMaxWidth().testTag("test_notif_btn"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (isBn) "AI টেস্ট নোটিফিকেশন পাঠান" else "Send AI Test Notification",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // AI Savings Friend Personality (Always Automatic — No Manual Selection)
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text =
                    if (isBn) "AI পার্সোনালিটি ও মেমরি" else "AI Personality & Memory",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              androidx.compose.material3.Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldPrimary.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f)),
              ) {
                Text(
                  text = if (isBn) "সর্বদা অটো" else "ALWAYS AUTO",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldBright,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            Text(
              text =
                if (isBn)
                  "আলাদা করে কোনো পার্সোনালিটি সিলেক্ট করার দরকার নেই — যখন যেভাবে প্রয়োজন (বন্ধুত্বপূর্ণ, উৎসাহদায়ক, পরামর্শমূলক বা শান্ত) AI নিজেই স্বয়ংক্রিয়ভাবে তার ধরন ঠিক করে নেবে।"
                else
                  "No manual selection needed — AI automatically adapts its tone (friendly, motivating, caring, or analytical) based on your situation.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = onOpenAiFriend,
              modifier = Modifier.fillMaxWidth().testTag("settings_open_ai_friend_btn"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.Psychology, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (isBn) "AI চ্যাট ও মেমরি খুলুন" else "Open AI Chat & Memory"
              )
            }
          }
        }
      }

      // Appearance & Language
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = strings.appearanceSection,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.languageLabel)
              OutlinedButton(onClick = onToggleLanguage) {
                Text(if (lang == AppLanguage.BN) "বাংলা (Switch to EN)" else "English (বাংলায় দেখুন)")
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.darkModeLabel)
              Switch(checked = settings.isDarkTheme, onCheckedChange = { onToggleTheme() })
            }
          }
        }
      }

      // Data, Export & Backup
      item {
        GlassFintechCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = strings.dataSection,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )

            OutlinedButton(
              onClick = onReopenOnboarding,
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.EditNote, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.editGoalBtn)
            }

            OutlinedButton(
              onClick = {
                scope.launch {
                  val csv = onExportCsv()
                  val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, "My Savings Challenge - History CSV")
                      putExtra(Intent.EXTRA_TEXT, csv)
                    }
                  context.startActivity(Intent.createChooser(shareIntent, strings.exportCsvBtn))
                }
              },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.exportCsvBtn)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { createBackupLauncher.launch("tanvir_savings_backup.json") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "ব্যাকআপ" else "Backup")
              }
              OutlinedButton(
                onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "রিস্টোর" else "Restore")
              }
            }

            OutlinedButton(
              onClick = onCheckForUpdates,
              modifier = Modifier.fillMaxWidth().testTag("check_app_updates_btn"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.SystemUpdate, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (isBn) "নতুন আপডেট চেক করুন (v${DeveloperConstants.APP_VERSION})"
                else "Check for Updates (v${DeveloperConstants.APP_VERSION})"
              )
            }

            OutlinedButton(
              onClick = { showPrivacyDialog = true },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.PrivacyTip, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.privacyPolicyBtn)
            }

            Button(
              onClick = { showResetDialog = true },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = CoralError),
            ) {
              Icon(Icons.Filled.RestartAlt, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.resetChallengeBtn, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text(strings.resetChallengeBtn, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (isBn)
            "আপনি কি নিশ্চিতভাবে বর্তমান চ্যালেঞ্জের সব লেনদেন এবং ৩৬৫-বক্সের অগ্রগতি মুছে নতুন করে শুরু করতে চান?"
          else
            "Are you sure you want to clear all transactions and 365-box progress for the active challenge?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onResetChallenge()
            showResetDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralError),
        ) {
          Text(if (isBn) "হ্যাঁ, রিসেট করুন" else "Yes, Reset")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDialog = false }) { Text(strings.confirmBoxCancel) }
      },
    )
  }

  if (showLocationDialog) {
    AlertDialog(
      onDismissRequest = { showLocationDialog = false },
      title = { Text(if (isBn) "আপনার অবস্থান নির্বাচন করুন" else "Select Approximate Location", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
              showLocationDialog = false
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isBn) "স্বয়ংক্রিয়ভাবে শহর শনাক্ত করুন" else "Detect Approximate City")
          }
          androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.height(220.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            items(DeveloperConstants.BANGLADESH_LOCATIONS.size) { idx ->
              val loc = DeveloperConstants.BANGLADESH_LOCATIONS[idx]
              androidx.compose.material3.Surface(
                onClick = {
                  onSetLocationLabel(loc)
                  showLocationDialog = false
                },
                shape = RoundedCornerShape(10.dp),
                color =
                  if (cloudProfile.localLocationLabel == loc) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = loc,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showLocationDialog = false }) { Text("বন্ধ করুন") }
      },
    )
  }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      title = { Text(strings.privacyPolicyBtn, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (isBn)
            "My Savings Challenge — গোপনীয়তা নীতি:\n\n" +
              "• আপনার বিস্তারিত আয়-খরচ ও সঞ্চয় লেনদেন সম্পূর্ণ নিরাপদে আপনার নিজস্ব ফোনে (Room & DataStore) সংরক্ষিত থাকে।\n" +
              "• আপনি Google দিয়ে সাইন-ইন করলে আপনার প্রোফাইল নাম, প্রোফাইল ছবি, ডিভাইসের মডেল, পাবলিক IP ঠিকানা, আনুমানিক জেলা, অ্যাপ খোলার সংখ্যা, নোটিফিকেশন প্রাপ্তি ও সাড়ার তথ্য এবং মোট/আজকের সঞ্চয়ের সারাংশ ক্লাউডে নিরাপদে সিঙ্ক হয়।\n" +
              "• প্রোফাইল ছবির জন্য Android Photo Picker ব্যবহৃত হয় (গ্যালারি পারমিশন প্রয়োজন হয় না)।\n" +
              "• অন্য কোনো ব্যবহারকারী আপনার তথ্য দেখতে পারেন না — শুধুমাত্র যাচাইকৃত ডেভেলপার সামগ্রিক পরিসংখ্যান দেখতে, কাস্টম নোটিফিকেশন ও অভিনন্দন পাঠাতে পারেন।\n" +
              "• JSON ব্যাকআপ এবং CSV এক্সপোর্ট সম্পূর্ণভাবে আপনার নিয়ন্ত্রণে থাকে।"
          else
            "My Savings Challenge — Privacy Policy:\n\n" +
              "• Detailed savings, income, and expense records stay locally on your device.\n" +
              "• When you sign in with Google, your name, profile photo, device model, public IP address, approximate city, open count, notification delivery/response metrics, and daily/total savings summary sync securely to Firebase Firestore.\n" +
              "• Zero-permission Android Photo Picker is used for profile pictures.\n" +
              "• Other users can never view your data; only the verified developer can view aggregate analytics and send notifications.\n" +
              "• You have full ownership via JSON Backup/Restore and CSV export."
        )
      },
      confirmButton = {
        TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
      },
    )
  }
}
