package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiChatUiState
import com.example.ai.AiFriendCombinedState
import com.example.ai.AiMemoryCategory
import com.example.ai.AiPersonality
import com.example.cloud.DeveloperConstants
import com.example.data.local.AiMemoryEntity
import com.example.data.local.AiMessageEntity
import com.example.domain.AppLanguage
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_REPLIES_BN =
  listOf(
    "৫০ টাকা জমা দাও",
    "১০০ টাকা জমা দাও",
    "এই মাসের খরচের বিশ্লেষণ দাও",
    "কোথায় খরচ কমাতে পারি?",
    "আজ হাতে ২০০ টাকা আছে",
    "আজকে পারব না",
    "আমার সঞ্চয়ের হিসাব দেখাও।",
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiFriendScreen(
  mainUiState: MainUiState,
  aiState: AiFriendCombinedState,
  chatUiState: AiChatUiState,
  onSendMessage: (String) -> Unit,
  onClearConversation: () -> Unit,
  onSelectPersonality: (AiPersonality) -> Unit,
  onAddMemory: (AiMemoryCategory, String) -> Unit,
  onUpdateMemory: (Long, AiMemoryCategory, String) -> Unit,
  onDeleteMemory: (Long) -> Unit,
  onDismissError: () -> Unit,
  onOpenWithdrawalAdvisor: () -> Unit = {},
  isDeveloperAccount: Boolean = false,
  onOpenDeveloperSupport: () -> Unit = {},
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val isBn = mainUiState.settings.language == AppLanguage.BN
  var inputText by remember { mutableStateOf("") }
  var showClearDialog by remember { mutableStateOf(false) }
  var showMemoryDialog by remember { mutableStateOf(false) }

  val voiceLauncher =
    androidx.activity.compose.rememberLauncherForActivityResult(
      androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
      if (result.resultCode == android.app.Activity.RESULT_OK) {
        val spoken =
          result.data
            ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (spoken.isNotEmpty()) {
          inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
        }
      }
    }

  val listState = rememberLazyListState()
  val isBusy = chatUiState is AiChatUiState.Loading || chatUiState is AiChatUiState.Streaming

  LaunchedEffect(aiState.messages.size, chatUiState) {
    val totalCount =
      aiState.messages.size + if (chatUiState is AiChatUiState.Loading || chatUiState is AiChatUiState.Streaming) 1 else 0
    if (totalCount > 0) {
      listState.animateScrollToItem(totalCount - 1)
    }
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
      // Premium Header Bar
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 3.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier =
                Modifier.size(46.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent)))
                  .padding(if (!isDeveloperAccount) 2.5.dp else 0.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (!isDeveloperAccount) {
                Image(
                  painter = painterResource(id = R.drawable.tanvir_avatar),
                  contentDescription = DeveloperConstants.DEVELOPER_NAME_BN,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(41.dp).clip(CircleShape),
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
                    else "আমার সঞ্চয় বন্ধু",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (!isDeveloperAccount) {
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
                  modifier = Modifier.size(7.dp).clip(CircleShape).background(EmeraldBright)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text =
                    if (!isDeveloperAccount) "ডেভেলপার AI মেন্টর • সর্বদা অটো"
                    else "সর্বদা অটো • মেমরি (${aiState.memories.size})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { showMemoryDialog = true },
              modifier = Modifier.testTag("ai_memory_btn"),
            ) {
              Icon(
                Icons.Filled.Psychology,
                contentDescription = "AI Memory",
                tint = GoldAccent,
              )
            }
            IconButton(
              onClick = { showClearDialog = true },
              modifier = Modifier.testTag("ai_clear_chat_btn"),
            ) {
              Icon(
                Icons.Filled.DeleteSweep,
                contentDescription = "Clear Chat",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Live Actual Balance Grounding Strip
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              if (isBn) "প্রকৃত জমা: ৳${mainUiState.totalSavedActive}"
              else "Actual Saved: ৳${mainUiState.totalSavedActive}",
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldBright,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (isBn) "আজ জমা: ৳${mainUiState.todaySaved}"
              else "Today: ৳${mainUiState.todaySaved}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (isBn) "বাকি: ৳${mainUiState.remainingAmount}"
              else "Left: ৳${mainUiState.remainingAmount}",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldPrimary.copy(alpha = 0.22f),
          ) {
            Text(
              text = if (isBn) "⚡ AI অটো-সেভ চালু" else "⚡ Auto-Save ON",
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldBright,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }

      // Error banner if service unavailable
      AnimatedVisibility(visible = chatUiState is AiChatUiState.Error) {
        val err = chatUiState as? AiChatUiState.Error
        if (err != null) {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            color = CoralError.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = err.message,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = onDismissError) { Text("OK") }
            }
          }
        }
      }

      // Chat Messages List
      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(aiState.messages, key = { it.id }) { msg ->
          ChatBubble(message = msg)
        }

        if (chatUiState is AiChatUiState.Loading) {
          item(key = "typing_indicator") {
            TypingIndicatorBubble()
          }
        } else if (chatUiState is AiChatUiState.Streaming) {
          item(key = "streaming_bubble") {
            StreamingAiBubble(text = chatUiState.partialText)
          }
        }
      }

      // Quick Reply Chips
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          onClick = onOpenWithdrawalAdvisor,
          shape = RoundedCornerShape(50),
          color = GoldAccent.copy(alpha = 0.2f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
          modifier = Modifier.testTag("ai_quick_withdrawal_chip"),
        ) {
          Text(
            text = if (isBn) "সঞ্চয় থেকে টাকা তুলতে চাই" else "Withdraw Advisor",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          )
        }
        QUICK_REPLIES_BN.forEach { quick ->
          Surface(
            onClick = { if (!isBusy) onSendMessage(quick) },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Text(
              text = quick,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
          }
        }
      }

      // Input Bar
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            placeholder = {
              Text(
                if (isBn) "সঞ্চয় বন্ধুকে কিছু লিখুন..." else "Write to your savings friend...",
                style = MaterialTheme.typography.bodyMedium,
              )
            },
            trailingIcon = {
              IconButton(
                onClick = {
                  val intent =
                    android.content.Intent(
                      android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                    ).apply {
                      putExtra(
                        android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                      )
                      putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                      putExtra(
                        android.speech.RecognizerIntent.EXTRA_PROMPT,
                        "বাংলায় কথা বলুন…",
                      )
                    }
                  runCatching { voiceLauncher.launch(intent) }.onFailure {
                    android.widget.Toast.makeText(
                      context,
                      "ভয়েস ইনপুট চালু করা যায়নি — দয়া করে লিখে জানান।",
                      android.widget.Toast.LENGTH_SHORT,
                    )
                      .show()
                  }
                },
                modifier = Modifier.testTag("ai_voice_input_btn"),
              ) {
                Icon(
                  Icons.Filled.Mic,
                  contentDescription = "বাংলায় ভয়েস ইনপুট",
                  tint = EmeraldPrimary,
                )
              }
            },
            maxLines = 3,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f).testTag("ai_chat_input"),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            onClick = {
              if (inputText.isNotBlank() && !isBusy) {
                val msg = inputText
                inputText = ""
                onSendMessage(msg)
              }
            },
            shape = CircleShape,
            color =
              if (inputText.isNotBlank() && !isBusy) EmeraldPrimary
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            modifier = Modifier.size(48.dp).testTag("ai_send_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }

  // Clear Conversation Confirmation
  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = {
        Text(
          if (isBn) "কথোপকথন মুছে ফেলবেন?" else "Clear Conversation?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          if (isBn)
            "আপনার চ্যাট হিস্ট্রি মুছে যাবে, তবে আপনার সঞ্চয় রেকর্ড এবং সংরক্ষিত মেমরি নিরাপদ থাকবে।"
          else "Chat messages will be cleared. Your savings records and saved memories stay safe."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onClearConversation()
            showClearDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralError),
        ) {
          Text(if (isBn) "পরিষ্কার করুন" else "Clear")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text(if (isBn) "বাতিল" else "Cancel")
        }
      },
    )
  }



  // Memory Manager Dialog (View / Add / Edit / Delete)
  if (showMemoryDialog) {
    AiMemoryManagerDialog(
      memories = aiState.memories,
      isBn = isBn,
      onDismiss = { showMemoryDialog = false },
      onAdd = onAddMemory,
      onUpdate = onUpdateMemory,
      onDelete = onDeleteMemory,
    )
  }
}

@Composable
private fun ChatBubble(message: AiMessageEntity) {
  val isUser = message.role == "user"
  val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    verticalAlignment = Alignment.Bottom,
  ) {
    if (!isUser) {
      Box(
        modifier =
          Modifier.size(30.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Filled.AutoAwesome,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(15.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
    }

    Surface(
      shape =
        RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomStart = if (isUser) 18.dp else 4.dp,
          bottomEnd = if (isUser) 4.dp else 18.dp,
        ),
      color =
        when {
          message.isError -> CoralError.copy(alpha = 0.16f)
          isUser -> EmeraldPrimary
          else -> MaterialTheme.colorScheme.surfaceVariant
        },
      border =
        if (!isUser)
          BorderStroke(
            1.dp,
            if (message.isError) CoralError.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
          )
        else null,
      modifier = Modifier.widthIn(max = 310.dp),
    ) {
      Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(
          text = message.text,
          style = MaterialTheme.typography.bodyLarge,
          color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = timeFmt.format(Date(message.timestamp)),
          style = MaterialTheme.typography.labelSmall,
          color =
            if (isUser) Color.White.copy(alpha = 0.78f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun StreamingAiBubble(text: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.Start,
    verticalAlignment = Alignment.Bottom,
  ) {
    Box(
      modifier =
        Modifier.size(30.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent))),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        Icons.Filled.AutoAwesome,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(15.dp),
      )
    }
    Spacer(modifier = Modifier.width(6.dp))
    Surface(
      shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
      modifier = Modifier.widthIn(max = 310.dp),
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }
  }
}

@Composable
private fun TypingIndicatorBubble() {
  val infinite = rememberInfiniteTransition(label = "typing")
  val a1 by infinite.animateFloat(0.25f, 1f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "d1")
  val a2 by infinite.animateFloat(0.25f, 1f, infiniteRepeatable(tween(550, delayMillis = 150), RepeatMode.Reverse), label = "d2")
  val a3 by infinite.animateFloat(0.25f, 1f, infiniteRepeatable(tween(550, delayMillis = 300), RepeatMode.Reverse), label = "d3")

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.Start,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(30.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent))),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        Icons.Filled.AutoAwesome,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(15.dp),
      )
    }
    Spacer(modifier = Modifier.width(6.dp))
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = "ভাবছে",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(a1, a2, a3).forEach { alpha ->
          Box(
            modifier =
              Modifier.size(7.dp)
                .alpha(alpha)
                .clip(CircleShape)
                .background(EmeraldBright)
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMemoryManagerDialog(
  memories: List<AiMemoryEntity>,
  isBn: Boolean,
  onDismiss: () -> Unit,
  onAdd: (AiMemoryCategory, String) -> Unit,
  onUpdate: (Long, AiMemoryCategory, String) -> Unit,
  onDelete: (Long) -> Unit,
) {
  var editingMemory by remember { mutableStateOf<AiMemoryEntity?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  if (showEditor) {
    var selectedCat by remember(editingMemory) {
      mutableStateOf(
        editingMemory?.let { AiMemoryCategory.fromId(it.category) } ?: AiMemoryCategory.PLANNED_EXPENSE
      )
    }
    var contentText by remember(editingMemory) { mutableStateOf(editingMemory?.content ?: "") }

    AlertDialog(
      onDismissRequest = { showEditor = false },
      title = {
        Text(
          if (editingMemory == null) {
            if (isBn) "নতুন মেমরি যোগ করুন" else "Add AI Memory"
          } else {
            if (isBn) "মেমরি এডিট করুন" else "Edit AI Memory"
          },
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AiMemoryCategory.entries.forEach { cat ->
              FilterChip(
                selected = selectedCat == cat,
                onClick = { selectedCat = cat },
                label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
              )
            }
          }
          OutlinedTextField(
            value = contentText,
            onValueChange = { contentText = it },
            label = { Text(if (isBn) "তথ্য লিখুন" else "Memory Detail") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          enabled = contentText.isNotBlank(),
          onClick = {
            val edit = editingMemory
            if (edit == null) onAdd(selectedCat, contentText)
            else onUpdate(edit.id, selectedCat, contentText)
            showEditor = false
            editingMemory = null
          },
        ) {
          Text(if (isBn) "সেভ করুন" else "Save")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showEditor = false
            editingMemory = null
          }
        ) {
          Text(if (isBn) "বাতিল" else "Cancel")
        }
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isBn) "AI মেমরি (${memories.size})" else "AI Memory (${memories.size})",
          fontWeight = FontWeight.Bold,
        )
        OutlinedButton(
          onClick = {
            editingMemory = null
            showEditor = true
          },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(if (isBn) "যোগ" else "Add")
        }
      }
    },
    text = {
      if (memories.isEmpty()) {
        Text(
          text =
            if (isBn)
              "এখনো কোনো ব্যক্তিগত মেমরি সংরক্ষিত হয়নি। আপনি চ্যাটে আসন্ন খরচ বা লক্ষ্য জানালে অথবা এখানে যোগ করলে সঞ্চয় বন্ধু তা মনে রাখবে।"
            else
              "No memories saved yet. Tell your AI friend about upcoming expenses or goals, or add one here.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(memories, key = { it.id }) { mem ->
            val cat = AiMemoryCategory.fromId(mem.category)
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isBn) cat.labelBn else cat.labelEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(text = mem.content, style = MaterialTheme.typography.bodyMedium)
                }
                IconButton(
                  onClick = {
                    editingMemory = mem
                    showEditor = true
                  }
                ) {
                  Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(onClick = { onDelete(mem.id) }) {
                  Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = CoralError,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("OK") }
    },
  )
}
