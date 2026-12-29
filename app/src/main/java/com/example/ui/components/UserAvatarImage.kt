package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.cloud.CloudAnalyticsRepository
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

/**
 * Displays a user's own avatar: custom resized Base64 bitmap -> Coil Google photoUrl -> gradient initial circle.
 * Never falls back to the developer's personal photo.
 */
@Composable
fun UserAvatarImage(
  displayName: String,
  photoBase64: String = "",
  photoUrl: String = "",
  size: Dp = 48.dp,
  showRing: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val bitmap = remember(photoBase64) { CloudAnalyticsRepository.decodeBase64Bitmap(photoBase64) }
  val initial =
    displayName
      .trim()
      .firstOrNull { it.isLetterOrDigit() }
      ?.uppercaseChar()
      ?.toString()
      ?: "স"

  val innerSize = if (showRing) size - 5.dp else size

  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .then(
          if (showRing) {
            Modifier.background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
              .padding(2.5.dp)
          } else {
            Modifier
          }
        ),
    contentAlignment = Alignment.Center,
  ) {
    when {
      bitmap != null -> {
        Image(
          bitmap = bitmap.asImageBitmap(),
          contentDescription = displayName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(innerSize).clip(CircleShape),
        )
      }
      photoUrl.isNotBlank() -> {
        AsyncImage(
          model = photoUrl,
          contentDescription = displayName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(innerSize).clip(CircleShape),
        )
      }
      else -> {
        Box(
          modifier =
            Modifier.size(innerSize)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF059669)))
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (innerSize.value * 0.42f).sp,
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}
