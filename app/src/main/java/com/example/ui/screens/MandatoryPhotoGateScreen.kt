package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cloud.CloudProfileUiState
import com.example.cloud.DeveloperConstants
import com.example.domain.AppLanguage
import com.example.ui.components.GlassFintechCard
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyInfo

/**
 * Mandatory profile photo gate shown immediately after Google Sign-In for regular users
 * who have not yet uploaded a personal photo. Uses the zero-permission Android Photo Picker
 * (ActivityResultContracts.PickVisualMedia) so no storage/gallery permissions are requested.
 * The resized JPEG base64 is synced directly into Firestore so the verified developer can view it.
 */
@Composable
fun MandatoryPhotoGateScreen(
  language: AppLanguage,
  profileState: CloudProfileUiState,
  onPickPhoto: (Uri) -> Unit,
) {
  val isBn = language == AppLanguage.BN
  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onPickPhoto(uri)
      }
    }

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
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 520.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 22.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(Color(0xFF0A2E2A), Color(0xFF0F3D35), Color(0xFF0D2137))
                )
              )
              .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier =
              Modifier.size(116.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                .padding(4.dp),
            contentAlignment = Alignment.Center,
          ) {
            if (profileState.localAvatarBase64.isNotBlank()) {
              UserAvatarImage(
                displayName = profileState.effectiveDisplayName,
                photoBase64 = profileState.localAvatarBase64,
                photoUrl = "",
                size = 108.dp,
              )
            } else {
              Box(
                modifier =
                  Modifier.size(108.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF06211E)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.AddAPhoto,
                  contentDescription = "Profile photo required",
                  tint = GoldAccent,
                  modifier = Modifier.size(46.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Text(
            text =
              if (isBn) "প্রোফাইল ছবি যুক্ত করুন (বাধ্যতামূলক)"
              else "Add Your Profile Photo (Required)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text =
              if (isBn)
                "অ্যাপটি ব্যবহার শুরু করতে অনুগ্রহ করে আপনার একটি ছবি যুক্ত করুন। ছবিটি আপনার প্রোফাইল ও আমাদের সুরক্ষিত ডাটাবেজে সংরক্ষিত থাকবে।"
              else
                "Please add a profile photo before starting. Your photo stays linked to your account in our secure database.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            enabled = !profileState.isSyncing,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("mandatory_pick_photo_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
          ) {
            if (profileState.isSyncing) {
              CircularProgressIndicator(
                color = Color(0xFF1F1300),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isBn) "ছবি সংরক্ষণ হচ্ছে..." else "Uploading...",
                color = Color(0xFF1F1300),
                fontWeight = FontWeight.Bold,
              )
            } else {
              Icon(
                Icons.Filled.CameraAlt,
                contentDescription = null,
                tint = Color(0xFF1F1300),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isBn) "গ্যালারি থেকে ছবি নির্বাচন করুন" else "Choose Photo From Gallery",
                color = Color(0xFF1F1300),
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      GlassFintechCard {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                .padding(2.dp)
          ) {
            Image(
              painter = painterResource(id = R.drawable.tanvir_avatar),
              contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(40.dp).clip(CircleShape),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text =
                  if (isBn) DeveloperConstants.DEVELOPER_NAME_BN
                  else DeveloperConstants.DEVELOPER_NAME_EN,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                Icons.Filled.Verified,
                contentDescription = null,
                tint = SkyInfo,
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text =
                if (isBn)
                  "আপনার ছবি যোগ হলে আমি আপনাকে ব্যক্তিগতভাবে চিনে রাখতে ও লাইভ অভিনন্দন জানাতে পারব!"
                else
                  "Adding your photo helps me recognize you and send personal congratulations!",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldPrimary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = EmeraldBright,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (isBn) "কোনো অতিরিক্ত গ্যালারি পারমিশন ছাড়াই নিরাপদ Android Photo Picker ব্যবহৃত হয়।"
              else "Uses Android's zero-permission Photo Picker for privacy and safety.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
