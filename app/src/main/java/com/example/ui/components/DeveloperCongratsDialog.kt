package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.cloud.DeveloperCongratsEvent
import com.example.cloud.DeveloperConstants
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

/**
 * Live celebratory dialog shown ONLY to regular (non-developer) users when they save money,
 * hit a milestone, or receive a real-time live congratulation pushed from the developer dashboard.
 */
@Composable
fun DeveloperCongratsDialog(
  event: DeveloperCongratsEvent,
  onDismiss: () -> Unit,
  onOpenDeveloperSupport: () -> Unit = {},
) {
  val context = LocalContext.current
  val infinite = rememberInfiniteTransition(label = "congrats_pulse")
  val scale by
    infinite.animateFloat(
      initialValue = 0.96f,
      targetValue = 1.05f,
      animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
      label = "avatar_pulse",
    )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .testTag("developer_congrats_dialog"),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(2.dp, GoldAccent.copy(alpha = 0.8f)),
      tonalElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Confetti badge pill
        Surface(
          shape = RoundedCornerShape(50),
          color = GoldAccent.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Filled.Celebration,
              contentDescription = null,
              tint = GoldAccent,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (event.isLiveFromDeveloper) "ডেভেলপারের লাইভ বার্তা 🎉"
                else event.milestoneTag ?: "অভিনন্দন!",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = GoldAccent,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Developer Avatar with animated halo
        Box(
          modifier =
            Modifier.size(84.dp)
              .scale(scale)
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(GoldAccent, EmeraldBright, EmeraldPrimary)))
              .padding(3.5.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.tanvir_avatar),
            contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(77.dp).clip(CircleShape),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = DeveloperConstants.DEVELOPER_NAME_BN,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            Icons.Filled.Verified,
            contentDescription = "Verified Developer",
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text =
            if (event.isLiveFromDeveloper) "অ্যাপ ডেভেলপার • সরাসরি অভিনন্দন"
            else "অ্যাপ ডেভেলপার • অটো অভিনন্দন বার্তা",
          style = MaterialTheme.typography.labelSmall,
          color = EmeraldBright,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
          border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = event.titleBn,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = GoldAccent,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = event.messageBn,
              style = MaterialTheme.typography.bodyMedium,
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              val shareText =
                "🎉 My Savings Challenge-এ আমি নতুন সঞ্চয় অর্জন করেছি!\n" +
                  "${event.milestoneTag ?: "প্রতিদিনের সঞ্চয়"}\n" +
                  "অ্যাপ ডেভেলপার: ${DeveloperConstants.DEVELOPER_NAME_BN}"
              val intent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
              context.startActivity(Intent.createChooser(intent, "অর্জন শেয়ার করুন"))
            },
            modifier = Modifier.weight(1f).height(48.dp).testTag("congrats_share_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("শেয়ার করুন")
          }
          Button(
            onClick = onDismiss,
            modifier = Modifier.weight(1.2f).height(48.dp).testTag("congrats_ok_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
          ) {
            Text("ধন্যবাদ! ❤️", fontWeight = FontWeight.Bold)
          }
        }

        if (event.isLiveFromDeveloper) {
          Spacer(modifier = Modifier.height(6.dp))
          androidx.compose.material3.TextButton(onClick = {
            onDismiss()
            onOpenDeveloperSupport()
          }) {
            Text(
              text = "ডেভেলপারের সাথে যোগাযোগ / দোয়া করুন",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
            )
          }
        }
      }
    }
  }
}
