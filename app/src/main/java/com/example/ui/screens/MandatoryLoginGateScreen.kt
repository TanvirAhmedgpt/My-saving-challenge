package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cloud.DeveloperConstants
import com.example.cloud.GoogleSignInButton
import com.example.domain.AppLanguage
import com.example.ui.components.GlassFintechCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo

/**
 * Mandatory Google/Gmail Sign-In Welcome Screen.
 * Users must authenticate with their real Google account via Credential Manager
 * so their savings history and profile remain remembered across sessions and devices.
 */
@Composable
fun MandatoryLoginGateScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onAuthSuccess: () -> Unit,
  onExploreApp: () -> Unit = {},
) {
  val isBn = language == AppLanguage.BN
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.background,
              EmeraldPrimary.copy(alpha = 0.14f),
              MaterialTheme.colorScheme.background,
            )
          )
        ),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 560.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top language toggle bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "My Savings Challenge",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = EmeraldBright,
        )
        Surface(
          onClick = onToggleLanguage,
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          modifier = Modifier.testTag("login_lang_toggle"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Filled.Translate,
              contentDescription = "Language",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isBn) "বাংলা / EN" else "EN / বাং",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Grand Welcome Hero Banner
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, EmeraldBright.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("welcome_login_banner"),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(
                    Color(0xFF0A2E2A),
                    Color(0xFF0F3D35),
                    Color(0xFF0D2137),
                  )
                )
              )
              .padding(22.dp)
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.size(72.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                  .padding(3.dp),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier =
                  Modifier.size(66.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF06211E)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Savings,
                  contentDescription = "My Savings Challenge",
                  tint = GoldAccent,
                  modifier = Modifier.size(38.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text =
                if (isBn) "My Savings Challenge-এ স্বাগতম!"
                else "Welcome to My Savings Challenge!",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text =
                if (isBn)
                  "আপনার প্রতিদিনের সঞ্চয়, লক্ষ্য ও অগ্রগতি সুরক্ষিতভাবে মনে রাখতে এবং আপনার অ্যাকাউন্টটি চিরতরে সংরক্ষণ করতে শুরুতেই Gmail (Google) অ্যাকাউন্ট দিয়ে লগইন করা বাধ্যতামূলক।"
                else
                  "To securely remember your savings progress, goals, and personalized history across sessions and devices, signing in with your Google (Gmail) account is required.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.88f),
              textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
              shape = RoundedCornerShape(50),
              color = GoldAccent.copy(alpha = 0.2f),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Filled.Lock,
                  contentDescription = null,
                  tint = GoldAccent,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    if (isBn) "নিরাপদ প্রবেশের জন্য Gmail লগইন আবশ্যক"
                    else "Google Sign-In Required to Continue",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldAccent,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // Primary Google (Gmail) Sign-In Button — kept right below the welcome banner for easy access
      GoogleSignInButton(
        label =
          if (isBn) "Gmail (Google) দিয়ে লগইন করে শুরু করুন"
          else "Sign In With Google (Gmail) to Continue",
        onAuthSuccess = {
          errorMessage = null
          onAuthSuccess()
        },
        onAuthError = { msg -> errorMessage = msg },
      )

      // Error message (if sign-in fails) — placed right beneath the button for clear visibility
      if (!errorMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = CoralError.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, CoralError.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
        ) {
          Text(
            text = errorMessage.orEmpty(),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      // Explore-only preview button (NOT Skip — read-only browsing until sign-in)
      OutlinedButton(
        onClick = onExploreApp,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, EmeraldBright.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("explore_app_btn"),
      ) {
        Icon(
          Icons.Filled.Visibility,
          contentDescription = null,
          tint = EmeraldBright,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isBn) "অ্যাপটি ঘুরে দেখুন" else "Explore the App",
          color = EmeraldBright,
          fontWeight = FontWeight.Bold,
        )
      }

      Text(
        text =
          if (isBn) "ঘুরে দেখার সময় সব স্ক্রিন দেখতে পারবেন; তবে কিছু জমা রাখতে বা ব্যবহার করতে Gmail লগইন প্রয়োজন হবে।"
          else "You can preview every screen freely; saving or recording requires Google Sign-In.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      // Why Mandatory Gmail Login Details Card
      GlassFintechCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text =
              if (isBn) "কেন Gmail দিয়ে লগইন করবেন?"
              else "Why Gmail Login Is Required",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          LoginBenefitRow(
            icon = Icons.Filled.CloudDone,
            tint = EmeraldBright,
            title =
              if (isBn) "আপনার সব সঞ্চয় মনে থাকবে"
              else "Never Lose Your Progress",
            desc =
              if (isBn) "কোন দিন কত জমা দিয়েছেন, কোন চ্যালেঞ্জ চলছে — আপনার Gmail-এর সাথে নিরাপদে সংরক্ষিত থাকবে।"
              else "Your selected savings method, streak, and totals stay safely linked to your account.",
          )
          LoginBenefitRow(
            icon = Icons.Filled.AutoAwesome,
            tint = GoldAccent,
            title =
              if (isBn) "ডেভেলপার AI মেন্টর ও লাইভ অভিনন্দন"
              else "Personal Mentor & Live Congrats",
            desc =
              if (isBn) "সঞ্চয় করলেই ডেভেলপারের পক্ষ থেকে ব্যক্তিগত পরামর্শ ও লাইভ অভিনন্দন বার্তা পাবেন।"
              else "Receive personalized daily guidance and live congratulations on every milestone.",
          )
          LoginBenefitRow(
            icon = Icons.Filled.Shield,
            tint = SkyInfo,
            title =
              if (isBn) "সম্পূর্ণ নিরাপদ ও প্রাইভেট"
              else "Private & Secure",
            desc =
              if (isBn) "আমরা কখনো আপনার Gmail পাসওয়ার্ড, OTP বা ব্যাংক তথ্য চাই না বা সংরক্ষণ করি না।"
              else "We never ask for passwords, OTPs, or banking credentials — powered by official Google Sign-In.",
          )
        }
      }

      // Heartfelt Message from Developer (Mohammad Tanvir Ahmed)
      GlassFintechCard(highlighted = true) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                  .padding(2.5.dp)
            ) {
              Image(
                painter = painterResource(id = R.drawable.tanvir_avatar),
                contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(43.dp).clip(CircleShape),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text =
                    if (isBn) DeveloperConstants.DEVELOPER_NAME_BN
                    else DeveloperConstants.DEVELOPER_NAME_EN,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  Icons.Filled.Verified,
                  contentDescription = "Verified Developer",
                  tint = SkyInfo,
                  modifier = Modifier.size(16.dp),
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Filled.VolunteerActivism,
                  contentDescription = null,
                  tint = GoldAccent,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text =
                    if (isBn) "ডেভেলপারের পক্ষ থেকে একটি বিনীত অনুরোধ"
                    else "A Warm Note From the Developer",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldAccent,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text =
                if (isBn)
                  "\"আসসালামু আলাইকুম প্রিয় ভাই ও বোনেরা! আমি অনেক যত্ন ও ভালোবাসা দিয়ে My Savings Challenge তৈরি করেছি, যেন আপনার প্রতিদিনের কষ্টার্জিত সঞ্চয়ের হিসাব কখনো হারিয়ে না যায়। দয়া করে আপনার নিজস্ব Gmail অ্যাকাউন্ট দিয়ে অবশ্যই লগইন করে নিন — এতে আপনার কোন সঞ্চয়টি চলছে, কত টাকা জমেছে সবকিছু নিরাপদে মনে থাকবে এবং আমিও আপনার পাশে থেকে উৎসাহ ও অভিনন্দন জানাতে পারব। আপনার সঞ্চয়ের সুন্দর যাত্রা শুভ হোক! ❤️\""
                else
                  "\"Assalamu Alaikum! I built My Savings Challenge with care so your daily savings journey is always safe and memorable. Please sign in with your own Gmail account before continuing — this ensures all your progress stays securely linked to you, and allows me to cheer you on and congratulate your milestones. Wishing you great success! ❤️\"",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

@Composable
private fun LoginBenefitRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  desc: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier =
        Modifier.size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(tint.copy(alpha = 0.15f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = desc,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/**
 * Shown whenever a user in Guest Explore Mode tries to save money, log income/expense,
 * chat with the AI mentor, or modify any settings/data.
 */
@Composable
fun LoginRequiredDialog(
  language: AppLanguage,
  onAuthSuccess: () -> Unit,
  onDismiss: () -> Unit,
) {
  val isBn = language == AppLanguage.BN
  var errorText by remember { mutableStateOf<String?>(null) }

  androidx.compose.ui.window.Dialog(
    onDismissRequest = onDismiss,
    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .testTag("login_required_dialog"),
      shape = RoundedCornerShape(26.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
      tonalElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
              .padding(3.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.tanvir_avatar),
            contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(58.dp).clip(CircleShape),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = if (isBn) DeveloperConstants.DEVELOPER_NAME_BN else DeveloperConstants.DEVELOPER_NAME_EN,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            Icons.Filled.Verified,
            contentDescription = "Verified Developer",
            tint = SkyInfo,
            modifier = Modifier.size(16.dp),
          )
        }

        Text(
          text =
            if (isBn) "ব্যবহার করতে Gmail লগইন করুন!"
            else "Sign In With Gmail to Use!",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = GoldAccent,
          textAlign = TextAlign.Center,
        )

        Text(
          text =
            if (isBn)
              "আপনি এখন অ্যাপটি ঘুরে দেখছেন। টাকা জমা রাখতে, আয়-খরচ লিখতে বা AI মেন্টরের সাথে কথা বলতে আপনার Gmail অ্যাকাউন্ট দিয়ে লগইন করুন — এতে আপনার সব সঞ্চয় সুরক্ষিতভাবে মনে থাকবে!"
            else
              "You're currently browsing in preview mode. Sign in with your Google (Gmail) account to save money, log income/expenses, or chat with the AI mentor so your progress stays safely remembered!",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        if (!errorText.isNullOrBlank()) {
          Text(
            text = errorText.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = CoralError,
            textAlign = TextAlign.Center,
          )
        }

        GoogleSignInButton(
          label = if (isBn) "Gmail (Google) দিয়ে লগইন করুন" else "Sign In With Google",
          onAuthSuccess = {
            errorText = null
            onAuthSuccess()
          },
          onAuthError = { msg -> errorText = msg },
        )

        androidx.compose.material3.TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("login_required_keep_exploring_btn"),
        ) {
          Text(
            text = if (isBn) "আরও ঘুরে দেখুন" else "Keep Exploring",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
