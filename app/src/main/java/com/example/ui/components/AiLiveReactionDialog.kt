package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ai.AiLiveReaction
import com.example.cloud.DeveloperConstants
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

/**
 * Shown automatically on app open (time-aware check-in) and right after every deposit,
 * 365-Day box completion, or skip with 1-tap quick save chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiLiveReactionDialog(
  reaction: AiLiveReaction,
  onDismiss: () -> Unit,
  onContinueInChat: () -> Unit,
  onQuickActionClick: (String) -> Unit = {},
) {
  val infinite = rememberInfiniteTransition(label = "ai_pulse")
  val pulseAlpha by
    infinite.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
      label = "pulse",
    )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("ai_live_reaction_dialog"),
      shape = RoundedCornerShape(26.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.65f)),
      tonalElevation = 8.dp,
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                  .padding(if (reaction.isDeveloperMentorPersona) 2.5.dp else 0.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (reaction.isDeveloperMentorPersona) {
                Image(
                  painter = painterResource(id = R.drawable.tanvir_avatar),
                  contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(43.dp).clip(CircleShape),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = "আমার সঞ্চয় বন্ধু",
                  tint = Color.White,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = reaction.titleBn,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (reaction.isDeveloperMentorPersona) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Verified Developer",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier =
                    Modifier.size(7.dp)
                      .alpha(if (reaction.isLoading || reaction.isStreaming) pulseAlpha else 1f)
                      .clip(CircleShape)
                      .background(EmeraldBright)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = reaction.badgeBn,
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldBright,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        if (!reaction.autoSavedSummaryBn.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldPrimary.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = EmeraldBright,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = reaction.autoSavedSummaryBn,
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldBright,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        ) {
          if (reaction.isLoading && reaction.text.isBlank()) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  if (reaction.isDeveloperMentorPersona) "${DeveloperConstants.DEVELOPER_NAME_BN} লিখছেন..."
                  else "আমার সঞ্চয় বন্ধু কথা বলছে...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Box(
                modifier =
                  Modifier.size(8.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(EmeraldBright)
              )
            }
          } else {
            Text(
              text = reaction.text,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(16.dp),
            )
          }
        }

        if (reaction.quickActionLabels.isNotEmpty() && !reaction.isLoading) {
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "১-ট্যাপে অটো সেভ করুন:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            reaction.quickActionLabels.forEach { label ->
              Surface(
                onClick = { onQuickActionClick(label) },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).height(48.dp).testTag("ai_reaction_dismiss_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("ঠিক আছে")
          }
          Button(
            onClick = onContinueInChat,
            modifier = Modifier.weight(1.3f).height(48.dp).testTag("ai_reaction_chat_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
          ) {
            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("উত্তর দিন", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
