package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cloud.CloudProfileUiState
import com.example.cloud.CloudUsersUiState
import com.example.cloud.DeveloperConstants
import com.example.cloud.GoogleSignInButton
import com.example.cloud.UserAnalyticsDoc
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.SavingsMethod
import com.example.ui.components.GlassFintechCard
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CONGRATS_PRESETS_BN =
  listOf(
    "মাশাআল্লাহ! দারুণ সঞ্চয় করছেন — এভাবেই এগিয়ে যান! 🎉",
    "অভিনন্দন! আপনার নিয়মিত সঞ্চয়ের অভ্যাস সত্যিই প্রশংসনীয়! ❤️",
    "দারুণ অগ্রগতি! আমি সবসময় আপনার পাশে আছি, এগিয়ে যান! 🌱",
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperAndSupportScreen(
  language: AppLanguage,
  profileState: CloudProfileUiState,
  allUsersState: CloudUsersUiState,
  onBack: () -> Unit,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  onSendCongrats: (targetUserId: String, targetUserName: String, message: String) -> Unit,
  onPublishBroadcast: (message: String) -> Unit,
  onSendCustomNotification: (targetUserId: String, targetUserName: String, title: String, message: String) -> Unit = { _, _, _, _ -> },
  onSendAutoAiReminders: (List<UserAnalyticsDoc>) -> Unit = {},
  savedGitHubRepo: String = "",
  onPublishAppUpdate: (
    versionCode: Int,
    versionName: String,
    downloadUrl: String,
    releaseNotes: String,
    githubRepo: String,
    notifyAllExistingUsers: Boolean,
    allUsers: List<UserAnalyticsDoc>,
  ) -> Unit = { _, _, _, _, _, _, _ -> },
  onCheckForUpdates: () -> Unit = {},
) {
  val context = LocalContext.current
  val isBn = language == AppLanguage.BN
  var searchQuery by remember { mutableStateOf("") }
  var selectedMethodFilter by remember { mutableStateOf("all") }
  var congratsTargetUser by remember { mutableStateOf<UserAnalyticsDoc?>(null) }
  var notifyTargetUser by remember { mutableStateOf<UserAnalyticsDoc?>(null) }
  var showBroadcastDialog by remember { mutableStateOf(false) }
  var showPublishUpdateDialog by remember { mutableStateOf(false) }

  fun copyNumber(label: String, number: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText(label, number))
    Toast.makeText(
      context,
      if (isBn) "$label নম্বর কপি হয়েছে: $number" else "$label number copied: $number",
      Toast.LENGTH_SHORT,
    ).show()
  }

  fun openExternalUrl(url: String) {
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
      Toast.makeText(context, "লিংকটি খোলা যায়নি।", Toast.LENGTH_SHORT).show()
    }
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("developer_back_btn"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Spacer(modifier = Modifier.width(6.dp))
          Column {
            Text(
              text =
                if (profileState.isVerifiedDeveloper) "ডেভেলপার ড্যাশবোর্ড ও সাপোর্ট"
                else if (isBn) "ডেভেলপার পরিচিতি ও সাপোর্ট"
                else "Developer & Support",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "My Savings Challenge • v${DeveloperConstants.APP_VERSION}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Developer Profile Hero Card (Tanvir's real avatar lives exclusively here & mentor persona)
      item {
        GlassFintechCard(highlighted = true) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.size(104.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                  .padding(3.5.dp)
            ) {
              Image(
                painter = painterResource(id = R.drawable.tanvir_avatar),
                contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(97.dp).clip(CircleShape),
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text =
                  if (isBn) DeveloperConstants.DEVELOPER_NAME_BN
                  else DeveloperConstants.DEVELOPER_NAME_EN,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Verified Developer",
                tint = SkyInfo,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text =
                if (isBn) "প্রতিষ্ঠাতা ও ডেভেলপার • My Savings Challenge"
                else "Founder & Developer • My Savings Challenge",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldBright,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  if (isBn) DeveloperConstants.EMOTIONAL_MESSAGE_BN
                  else DeveloperConstants.EMOTIONAL_MESSAGE_EN,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp),
              )
            }
          }
        }
      }

      // Donation (bKash / Nagad) & Social Links Card
      item {
        GlassFintechCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.VolunteerActivism,
                contentDescription = null,
                tint = GoldAccent,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (isBn) "সহায়তা / ডোনেশন ও যোগাযোগ"
                  else "Voluntary Support & Contact",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            // bKash Copy Row
            PaymentCopyRow(
              brand = if (isBn) "বিকাশ (bKash)" else "bKash",
              number = DeveloperConstants.DONATION_NUMBER,
              accentColor = Color(0xFFE2136E),
              onCopy = { copyNumber("bKash", DeveloperConstants.DONATION_NUMBER) },
              testTag = "copy_bkash_btn",
            )

            // Nagad Copy Row
            PaymentCopyRow(
              brand = if (isBn) "নগদ (Nagad)" else "Nagad",
              number = DeveloperConstants.DONATION_NUMBER,
              accentColor = Color(0xFFF7941D),
              onCopy = { copyNumber("Nagad", DeveloperConstants.DONATION_NUMBER) },
              testTag = "copy_nagad_btn",
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { openExternalUrl(DeveloperConstants.WHATSAPP_URL) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_whatsapp_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
              ) {
                Text(
                  text = "WhatsApp",
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
              }
              Button(
                onClick = { openExternalUrl(DeveloperConstants.FACEBOOK_URL) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_facebook_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
              ) {
                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Facebook", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }

            OutlinedButton(
              onClick = {
                val inviteText =
                  "প্রতিদিন একটু একটু করে সঞ্চয় করতে ব্যবহার করুন My Savings Challenge!\n" +
                    "স্মার্ট দৈনিক টার্গেট, ৩৬৫-দিনের চ্যালেঞ্জ, আয়-খরচ রিপোর্ট এবং AI মেন্টর।\n" +
                    "ডেভেলপার: ${DeveloperConstants.DEVELOPER_NAME_BN}\n" +
                    "যোগাযোগ: ${DeveloperConstants.FACEBOOK_URL}"
                val sendIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, inviteText)
                  }
                context.startActivity(Intent.createChooser(sendIntent, "অ্যাপটি শেয়ার করুন"))
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_app_invite_btn"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(if (isBn) "বন্ধুদের সাথে অ্যাপটি শেয়ার করুন" else "Share App With Friends")
            }
          }
        }
      }

      // Live Broadcast Card (visible to signed-in users; editable strictly by verified developer)
      if (profileState.broadcast != null || profileState.isVerifiedDeveloper) {
        item {
          GlassFintechCard {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Campaign, contentDescription = null, tint = EmeraldBright)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (isBn) "ডেভেলপারের লাইভ বার্তা" else "Developer Daily Tip",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (profileState.isVerifiedDeveloper) {
                  TextButton(onClick = { showBroadcastDialog = true }) {
                    Text(if (isBn) "নতুন বার্তা" else "Update", fontWeight = FontWeight.Bold)
                  }
                }
              }
              Text(
                text =
                  profileState.broadcast?.message?.takeIf { it.isNotBlank() }
                    ?: "এখনো কোনো ব্রডকাস্ট বার্তা দেওয়া হয়নি। উপরের বাটনে ক্লিক করে সব ব্যবহারকারীর জন্য একটি অনুপ্রেরণামূলক বার্তা লিখুন!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      // Developer Auto-Update & GitHub Release Publisher Card (Admin-only)
      if (profileState.isVerifiedDeveloper) {
        item {
          val latestPublishedVer =
            profileState.broadcast?.latestVersionName?.takeIf { it.isNotBlank() }
              ?: DeveloperConstants.APP_VERSION
          val activeRepo =
            profileState.broadcast?.githubRepo?.takeIf { it.isNotBlank() } ?: savedGitHubRepo
          GlassFintechCard(highlighted = true) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = GoldAccent)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "অটো-আপডেট ও GitHub রিলিজ কন্ট্রোল",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              Text(
                text =
                  "বর্তমান অ্যাপ: v${DeveloperConstants.APP_VERSION} (Build ${com.example.BuildConfig.VERSION_CODE})\n" +
                    "প্রকাশিত আপডেট: v$latestPublishedVer" +
                    if (activeRepo.isNotBlank()) " • GitHub: $activeRepo" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = { showPublishUpdateDialog = true },
                  modifier = Modifier.weight(1f).height(48.dp).testTag("publish_app_update_btn"),
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                ) {
                  Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("আপডেট পাবলিশ করুন", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                  onClick = onCheckForUpdates,
                  modifier = Modifier.height(48.dp).testTag("dev_check_update_btn"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text("চেক", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // Cloud Auth & Live Multi-User Analytics Dashboard Section
      item {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            if (profileState.isVerifiedDeveloper) "📊 লাইভ ব্যবহারকারী বিশ্লেষণ (Admin)"
            else if (isBn) "☁️ ক্লাউড সিঙ্ক ও আপনার তথ্য"
            else "Cloud Sync & Status",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      when {
        profileState.currentUser == null -> {
          item {
            GlassFintechCard {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text =
                    if (isBn)
                      "আপনার ছবি, ডিভাইস ও সঞ্চয় ক্লাউডে সিঙ্ক করতে Google দিয়ে সাইন-ইন করুন। ডেভেলপার (${DeveloperConstants.DEVELOPER_ADMIN_EMAIL}) সাইন-ইন করলে লাইভ ইউজার ড্যাশবোর্ড আনলক হবে।"
                    else
                      "Sign in with Google to sync your profile photo and progress. Verified developer access unlocks live multi-user analytics.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GoogleSignInButton(
                  onAuthSuccess = onAuthSuccess,
                  onAuthError = onAuthError,
                )
              }
            }
          }
        }

        !profileState.isVerifiedDeveloper -> {
          item {
            GlassFintechCard {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  UserAvatarImage(
                    displayName = profileState.effectiveDisplayName,
                    photoBase64 = profileState.effectivePhotoBase64,
                    photoUrl = profileState.effectivePhotoUrl,
                    size = 48.dp,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = profileState.effectiveDisplayName,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = profileState.currentUser.email.orEmpty(),
                      style = MaterialTheme.typography.labelSmall,
                      color = EmeraldBright,
                    )
                  }
                }
                Text(
                  text =
                    if (isBn)
                      "সকল ব্যবহারকারীর সামগ্রিক পরিসংখ্যান গোপনীয়তার কারণে শুধুমাত্র যাচাইকৃত ডেভেলপারের জন্য সংরক্ষিত। আপনার নিজস্ব তথ্য নিরাপদে সিঙ্ক হচ্ছে।"
                    else
                      "Global user analytics are restricted to the verified developer for privacy. Your own profile syncs securely.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        else -> {
          when (allUsersState) {
            CloudUsersUiState.Idle,
            CloudUsersUiState.Loading -> {
              item {
                Box(
                  modifier = Modifier.fillMaxWidth().padding(32.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator(color = EmeraldBright)
                }
              }
            }

            is CloudUsersUiState.Error -> {
              item {
                GlassFintechCard {
                  Text(
                    text = allUsersState.message,
                    color = CoralError,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                  )
                }
              }
            }

            is CloudUsersUiState.Success -> {
              val allUsers = allUsersState.users
              val totalOpens = allUsers.sumOf { it.openCount }
              val totalNetSaved = allUsers.sumOf { it.netSaved }
              val totalNotifsSent = allUsers.sumOf { it.notificationsSentCount }
              val activeTodayCount = allUsers.count { it.todaySaved > 0L }
              val inactiveCount = allUsers.count { it.todaySaved == 0L && it.userId != profileState.currentUser?.uid }

              item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    AdminKpiCard(
                      label = "মোট ইউজার",
                      value = "${allUsers.size} জন ($activeTodayCount আজ সক্রিয়)",
                      icon = Icons.Filled.Group,
                      tint = EmeraldBright,
                      modifier = Modifier.weight(1f),
                    )
                    AdminKpiCard(
                      label = "মোট প্রবেশ",
                      value = "$totalOpens বার",
                      icon = Icons.Filled.TouchApp,
                      tint = SkyInfo,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    AdminKpiCard(
                      label = "মোট নিট সঞ্চয়",
                      value = "৳$totalNetSaved",
                      icon = Icons.Filled.Savings,
                      tint = GoldAccent,
                      modifier = Modifier.weight(1f),
                    )
                    AdminKpiCard(
                      label = "পাঠানো নোটিফিকেশন",
                      value = "$totalNotifsSent টি",
                      icon = Icons.Filled.NotificationsActive,
                      tint = EmeraldPrimary,
                      modifier = Modifier.weight(1f),
                    )
                  }

                  if (inactiveCount > 0) {
                    Button(
                      onClick = { onSendAutoAiReminders(allUsers) },
                      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_auto_ai_inactive_btn"),
                      shape = RoundedCornerShape(14.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    ) {
                      Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = "অনিয়মিত $inactiveCount জনকে অটো AI রিমাইন্ডার পাঠান",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }

              item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("নাম, ডিভাইস, IP বা জেলা খুঁজুন...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilterChip(
                      selected = selectedMethodFilter == "all",
                      onClick = { selectedMethodFilter = "all" },
                      label = { Text("সব (${allUsers.size})") },
                    )
                    SavingsMethod.entries.forEach { m ->
                      val cnt = allUsers.count { it.selectedMethod == m.id }
                      FilterChip(
                        selected = selectedMethodFilter == m.id,
                        onClick = { selectedMethodFilter = m.id },
                        label = { Text("${AppStrings.methodLabel(m, language)} ($cnt)") },
                      )
                    }
                  }
                }
              }

              val filtered =
                allUsers.filter { u ->
                  val matchesMethod =
                    selectedMethodFilter == "all" || u.selectedMethod == selectedMethodFilter
                  val q = searchQuery.trim().lowercase()
                  val matchesQuery =
                    q.isEmpty() ||
                      u.displayName.lowercase().contains(q) ||
                      u.deviceModel.lowercase().contains(q) ||
                      u.locationLabel.lowercase().contains(q) ||
                      u.lastIpAddress.lowercase().contains(q)
                  matchesMethod && matchesQuery
                }

              if (filtered.isEmpty()) {
                item {
                  GlassFintechCard {
                    Text(
                      text = "এই ফিল্টারে কোনো ব্যবহারকারী পাওয়া যায়নি।",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(16.dp),
                    )
                  }
                }
              } else {
                items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
                  AdminUserAnalyticsCard(
                    user = u,
                    language = language,
                    onSendCongratsClick = { congratsTargetUser = u },
                    onSendCustomNotifyClick = { notifyTargetUser = u },
                  )
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  // Admin Send Live Congratulation Dialog
  congratsTargetUser?.let { target ->
    var customText by remember(target.userId) { mutableStateOf(CONGRATS_PRESETS_BN.first()) }
    AlertDialog(
      onDismissRequest = { congratsTargetUser = null },
      title = {
        Text(
          text = "🎉 ${target.displayName}-কে অভিনন্দন",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "এই বার্তাটি ব্যবহারকারীর ফোনে লাইভ অভিনন্দন পপআপ ও নোটিফিকেশন হিসেবে যাবে।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CONGRATS_PRESETS_BN.forEachIndexed { idx, preset ->
              FilterChip(
                selected = customText == preset,
                onClick = { customText = preset },
                label = { Text("প্রিসেট ${idx + 1}") },
              )
            }
          }
          OutlinedTextField(
            value = customText,
            onValueChange = { if (it.length <= 400) customText = it },
            label = { Text("অভিনন্দন বার্তা") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSendCongrats(target.userId, target.displayName, customText)
            congratsTargetUser = null
          },
          enabled = customText.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        ) {
          Text("পাঠান 🎉", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { congratsTargetUser = null }) { Text("বাতিল") }
      },
    )
  }

  // Admin Send Custom Notification Dialog
  notifyTargetUser?.let { target ->
    val firstName = target.displayName.substringBefore(" ").ifBlank { "বন্ধু" }
    var notifTitle by remember(target.userId) {
      mutableStateOf("${DeveloperConstants.DEVELOPER_NAME_BN} • ব্যক্তিগত বার্তা")
    }
    var notifBody by remember(target.userId) {
      mutableStateOf("আসসালামু আলাইকুম $firstName! আজকে এখনো আপনার সঞ্চয় দেখা যায়নি — সুযোগ পেলে অল্প হলেও আজ জমা করুন!")
    }
    AlertDialog(
      onDismissRequest = { notifyTargetUser = null },
      title = {
        Text(
          text = "🔔 ${target.displayName}-কে নোটিফিকেশন",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "এই বার্তাটি সরাসরি ব্যবহারকারীর ফোনে নোটিফিকেশন ও পপআপ হিসেবে পৌঁছে যাবে এবং রেসপন্স ট্র্যাক হবে।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = notifTitle,
            onValueChange = { if (it.length <= 120) notifTitle = it },
            label = { Text("শিরোনাম") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = notifBody,
            onValueChange = { if (it.length <= 400) notifBody = it },
            label = { Text("নোটিফিকেশন বার্তা") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSendCustomNotification(target.userId, target.displayName, notifTitle, notifBody)
            notifyTargetUser = null
          },
          enabled = notifBody.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = SkyInfo),
        ) {
          Text("পাঠান 🔔", fontWeight = FontWeight.Bold, color = Color(0xFF061B2E))
        }
      },
      dismissButton = {
        TextButton(onClick = { notifyTargetUser = null }) { Text("বাতিল") }
      },
    )
  }

  // Admin Broadcast Dialog
  if (showBroadcastDialog) {
    var tipText by remember { mutableStateOf(profileState.broadcast?.message.orEmpty()) }
    AlertDialog(
      onDismissRequest = { showBroadcastDialog = false },
      title = { Text("📢 সব ব্যবহারকারীকে বার্তা পাঠান", fontWeight = FontWeight.Bold) },
      text = {
        OutlinedTextField(
          value = tipText,
          onValueChange = { if (it.length <= 500) tipText = it },
          label = { Text("টিপস / ঈদ শুভেচ্ছা / অনুপ্রেরণা") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onPublishBroadcast(tipText)
            showBroadcastDialog = false
          },
          enabled = tipText.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        ) {
          Text("প্রকাশ করুন", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showBroadcastDialog = false }) { Text("বাতিল") }
      },
    )
  }

  // Admin App Update Publisher Dialog
  if (showPublishUpdateDialog) {
    val existingBroadcast = profileState.broadcast
    val nextSuggestedCode =
      maxOf(
        com.example.BuildConfig.VERSION_CODE + 1,
        (existingBroadcast?.latestVersionCode?.toInt() ?: 0) + 1,
      )
    var verCodeText by remember { mutableStateOf(nextSuggestedCode.toString()) }
    var verNameText by remember {
      mutableStateOf(
        existingBroadcast?.latestVersionName?.takeIf { it.isNotBlank() }
          ?: DeveloperConstants.APP_VERSION
      )
    }
    var githubRepoText by remember {
      mutableStateOf(
        existingBroadcast?.githubRepo?.takeIf { it.isNotBlank() } ?: savedGitHubRepo
      )
    }
    var downloadUrlText by remember {
      mutableStateOf(existingBroadcast?.updateDownloadUrl.orEmpty())
    }
    var releaseNotesText by remember {
      mutableStateOf(
        existingBroadcast?.updateNotes?.takeIf { it.isNotBlank() }
          ?: "নতুন অটো-আপডেট ফিচার, আরও দ্রুত AI এবং বাগ ফিক্স যুক্ত হয়েছে।"
      )
    }
    var notifyExistingUsers by remember { mutableStateOf(true) }
    val currentUsersList = (allUsersState as? CloudUsersUiState.Success)?.users.orEmpty()

    AlertDialog(
      onDismissRequest = { showPublishUpdateDialog = false },
      title = { Text("🚀 নতুন আপডেট পাবলিশ করুন", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "GitHub Repo দিলে ভবিষ্যতের সব GitHub Release অটোমেটিক সবার অ্যাপে দেখাবে। আগের ইউজারদের জন্য নোটিফিকেশনও একসাথে পাঠাতে পারবেন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = verNameText,
              onValueChange = { if (it.length <= 20) verNameText = it },
              label = { Text("ভার্সন (যেমন 1.2)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = verCodeText,
              onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) verCodeText = it },
              label = { Text("কোড") },
              singleLine = true,
              modifier = Modifier.weight(0.75f),
            )
          }
          OutlinedTextField(
            value = githubRepoText,
            onValueChange = { if (it.length <= 180) githubRepoText = it },
            label = { Text("GitHub Repo (username/repo)") },
            placeholder = { Text("tanvir/my-savings-challenge") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = downloadUrlText,
            onValueChange = { if (it.length <= 480) downloadUrlText = it },
            label = { Text("APK / Release লিংক (ঐচ্ছিক)") },
            placeholder = { Text("https://github.com/.../releases/latest") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = releaseNotesText,
            onValueChange = { if (it.length <= 450) releaseNotesText = it },
            label = { Text("নতুন কী এসেছে (Release Notes)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          if (currentUsersList.isNotEmpty()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Checkbox(
                checked = notifyExistingUsers,
                onCheckedChange = { notifyExistingUsers = it },
              )
              Text(
                text = "আগের ${currentUsersList.size} জন ব্যবহারকারীকেও নোটিফিকেশন পাঠান",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val code = verCodeText.toIntOrNull() ?: nextSuggestedCode
            onPublishAppUpdate(
              code,
              verNameText,
              downloadUrlText,
              releaseNotesText,
              githubRepoText,
              notifyExistingUsers,
              currentUsersList,
            )
            showPublishUpdateDialog = false
          },
          enabled = verNameText.isNotBlank() && (downloadUrlText.isNotBlank() || githubRepoText.isNotBlank()),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        ) {
          Text("পাবলিশ 🚀", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showPublishUpdateDialog = false }) { Text("বাতিল") }
      },
    )
  }
}

@Composable
private fun PaymentCopyRow(
  brand: String,
  number: String,
  accentColor: Color,
  onCopy: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accentColor.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = brand,
          style = MaterialTheme.typography.labelMedium,
          color = accentColor,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = number,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      OutlinedButton(
        onClick = onCopy,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag(testTag),
      ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $brand", modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("কপি")
      }
    }
  }
}

@Composable
private fun AdminKpiCard(
  label: String,
  value: String,
  icon: ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  GlassFintechCard(modifier = modifier) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AdminUserAnalyticsCard(
  user: UserAnalyticsDoc,
  language: AppLanguage,
  onSendCongratsClick: () -> Unit,
  onSendCustomNotifyClick: () -> Unit,
) {
  val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
  val lastOpenStr = user.lastOpenAt?.toDate()?.let { dateFmt.format(it) } ?: "N/A"
  val lastRespStr = user.lastResponseAt?.toDate()?.let { dateFmt.format(it) } ?: "এখনো না"
  val methodLabel = AppStrings.methodLabel(SavingsMethod.fromId(user.selectedMethod), language)
  val savedToday = user.todaySaved > 0L
  val isResponding = user.responseStatus == "responding" || user.todaySaved > 0L || user.responseCount > 0L

  GlassFintechCard {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          UserAvatarImage(
            displayName = user.displayName,
            photoBase64 = user.photoBase64,
            photoUrl = user.photoUrl,
            size = 52.dp,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = user.displayName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "শেষ প্রবেশ: $lastOpenStr • ${user.openCount} বার",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = if (savedToday) EmeraldPrimary.copy(alpha = 0.2f) else GoldAccent.copy(alpha = 0.16f),
        ) {
          Text(
            text = if (savedToday) "আজ ৳${user.todaySaved} ✅" else "আজ জমা নেই",
            style = MaterialTheme.typography.labelSmall,
            color = if (savedToday) EmeraldBright else GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = SkyInfo, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${user.deviceModel} • ${user.androidVersion}",
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = user.locationLabel.ifBlank { "অজানা লোকেশন" },
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Wifi, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "IP: ${user.lastIpAddress.ifBlank { "অফলাইন" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text("পদ্ধতি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(methodLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("নিট সঞ্চয়", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("৳${user.netSaved}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldBright)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("টার্গেট", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("৳${user.targetAmount}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GoldAccent)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("স্ট্রিক", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${user.streakDays} দিন", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isResponding) EmeraldPrimary.copy(alpha = 0.1f) else CoralError.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "🔔 নোটিফিকেশন: ${user.notificationsSentCount} টি",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text =
              if (isResponding) "সাড়া দিয়েছেন (${user.responseCount}) • $lastRespStr"
              else "সাড়া দেননি • ফলো-আপ প্রয়োজন",
            style = MaterialTheme.typography.labelSmall,
            color = if (isResponding) EmeraldBright else CoralError,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (user.totalWithdrawn > 0) {
        Text(
          text = "মোট জমা: ৳${user.totalSaved} • উত্তোলন: ৳${user.totalWithdrawn}",
          style = MaterialTheme.typography.labelSmall,
          color = CoralError,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onSendCongratsClick,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
        ) {
          Icon(Icons.Filled.Celebration, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("অভিনন্দন", color = GoldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Button(
          onClick = onSendCustomNotifyClick,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SkyInfo),
        ) {
          Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Color(0xFF061B2E), modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("নোটিফিকেশন", color = Color(0xFF061B2E), fontWeight = FontWeight.Bold, maxLines = 1)
        }
      }
    }
  }
}
