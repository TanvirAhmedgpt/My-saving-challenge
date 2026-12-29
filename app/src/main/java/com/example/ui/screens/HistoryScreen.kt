package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.SavingsMethod
import com.example.domain.SmartSavingsEngine
import com.example.domain.TransactionStatus
import com.example.ui.components.GlassFintechCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onUpdateTransaction: (txId: Long, newAmount: Int, newNote: String) -> Unit,
  onDeleteTransaction: (txId: Long) -> Unit,
  onDeleteWithdrawal: (withdrawalId: Long) -> Unit = {},
) {
  val lang = uiState.settings.language
  val isBn = lang == AppLanguage.BN
  var searchQuery by remember { mutableStateOf("") }
  var showWithdrawalsTab by remember { mutableStateOf(false) }
  var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
  var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }
  var deletingWithdrawal by remember { mutableStateOf<com.example.data.local.WithdrawalEntity?>(null) }

  val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
  val filtered =
    remember(uiState.allTransactions, searchQuery) {
      if (searchQuery.isBlank()) uiState.allTransactions
      else {
        val q = searchQuery.trim().lowercase()
        uiState.allTransactions.filter { tx ->
          tx.note.lowercase().contains(q) ||
            tx.amount.toString().contains(q) ||
            tx.dateKey.contains(q)
        }
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = strings.historyTitle,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          placeholder = {
            Text(if (isBn) "নোট, টাকা বা তারিখ খুঁজুন..." else "Search note, amount, or date...")
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
          shape = RoundedCornerShape(16.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          androidx.compose.material3.FilterChip(
            selected = !showWithdrawalsTab,
            onClick = { showWithdrawalsTab = false },
            label = { Text(if (isBn) "জমা (${uiState.allTransactions.size})" else "Deposits (${uiState.allTransactions.size})") },
            modifier = Modifier.testTag("history_tab_deposits"),
          )
          androidx.compose.material3.FilterChip(
            selected = showWithdrawalsTab,
            onClick = { showWithdrawalsTab = true },
            label = { Text(if (isBn) "উত্তোলন (${uiState.allWithdrawals.size})" else "Withdrawals (${uiState.allWithdrawals.size})") },
            modifier = Modifier.testTag("history_tab_withdrawals"),
          )
        }
      }

      if (showWithdrawalsTab) {
        val filteredW =
          if (searchQuery.isBlank()) uiState.allWithdrawals
          else {
            val q = searchQuery.trim().lowercase()
            uiState.allWithdrawals.filter { w ->
              w.reason.lowercase().contains(q) ||
                w.amount.toString().contains(q) ||
                w.dateKey.contains(q)
            }
          }
        if (filteredW.isEmpty()) {
          item {
            GlassFintechCard {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  Icons.Filled.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(42.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = if (isBn) "এখনো কোনো উত্তোলনের রেকর্ড নেই।" else "No withdrawal records yet.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(filteredW, key = { "w_${it.id}" }) { w ->
            val cls = com.example.domain.WithdrawalClassification.fromId(w.classificationId)
            val badgeColor =
              when (cls) {
                com.example.domain.WithdrawalClassification.ESSENTIAL -> EmeraldBright
                com.example.domain.WithdrawalClassification.IMPORTANT_NON_URGENT -> GoldAccent
                com.example.domain.WithdrawalClassification.OPTIONAL -> CoralError
              }
            GlassFintechCard {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "- ${SmartSavingsEngine.formatTaka(w.amount, lang)}",
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = CoralError,
                    )
                    Text(
                      text = dateFmt.format(Date(w.timestamp)),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = badgeColor.copy(alpha = 0.16f),
                    ) {
                      Text(
                        text = if (isBn) cls.labelBn else cls.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                    IconButton(onClick = { deletingWithdrawal = w }) {
                      Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete withdrawal",
                        tint = CoralError,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }
                if (w.reason.isNotBlank()) {
                  Text(
                    text = if (isBn) "কারণ: ${w.reason}" else "Reason: ${w.reason}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                  )
                }
                if (w.aiRecommendation.isNotBlank()) {
                  Text(
                    text = "AI: ${w.aiRecommendation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text =
                    if (isBn) "অবশিষ্ট সঞ্চয় ছিল: ৳${w.balanceAfter} • নিশ্চিতকৃত"
                    else "Balance after: ৳${w.balanceAfter} • Confirmed",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      } else if (filtered.isEmpty()) {
        item {
          GlassFintechCard {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                Icons.Filled.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(42.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = strings.noTransactionsYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(filtered, key = { it.id }) { tx ->
          val method = SavingsMethod.fromId(tx.methodId)
          val status = TransactionStatus.fromId(tx.statusId)

          GlassFintechCard {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = SmartSavingsEngine.formatTaka(tx.amount, lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldBright,
                  )
                  Text(
                    text = dateFmt.format(Date(tx.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color =
                      if (status == TransactionStatus.EDITED)
                        MaterialTheme.colorScheme.secondaryContainer
                      else MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text =
                        if (status == TransactionStatus.EDITED) {
                          if (isBn) "এডিট করা" else "Edited"
                        } else {
                          if (isBn) "সম্পন্ন" else "Completed"
                        },
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                  IconButton(
                    onClick = { editingTx = tx },
                    modifier = Modifier.testTag("edit_tx_${tx.id}"),
                  ) {
                    Icon(
                      Icons.Filled.Edit,
                      contentDescription = "Edit",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  IconButton(
                    onClick = { deletingTx = tx },
                    modifier = Modifier.testTag("delete_tx_${tx.id}"),
                  ) {
                    Icon(
                      Icons.Filled.Delete,
                      contentDescription = "Delete",
                      tint = CoralError,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = AppStrings.methodLabel(method, lang),
                  style = MaterialTheme.typography.labelMedium,
                  color = GoldAccent,
                )
                if (tx.challengeDayNumber != null) {
                  Text(
                    text = "Box #${tx.challengeDayNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              if (tx.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = tx.note,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }

  editingTx?.let { tx ->
    var amountText by remember(tx.id) { mutableStateOf(tx.amount.toString()) }
    var noteText by remember(tx.id) { mutableStateOf(tx.note) }

    AlertDialog(
      onDismissRequest = { editingTx = null },
      title = { Text(strings.editTxTitle, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = amountText,
            onValueChange = { if (it.all(Char::isDigit)) amountText = it },
            label = { Text(if (isBn) "পরিমাণ (৳)" else "Amount (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text(strings.noteOptionalLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val newAmt = amountText.toIntOrNull()?.coerceAtLeast(1) ?: tx.amount
            onUpdateTransaction(tx.id, newAmt, noteText)
            editingTx = null
          }
        ) {
          Text(if (isBn) "সেভ করুন" else "Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingTx = null }) { Text(strings.confirmBoxCancel) }
      },
    )
  }

  deletingTx?.let { tx ->
    AlertDialog(
      onDismissRequest = { deletingTx = null },
      title = { Text(strings.deleteTxTitle, fontWeight = FontWeight.Bold) },
      text = { Text("${strings.deleteTxDesc}\n(৳${tx.amount})") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTransaction(tx.id)
            deletingTx = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralError),
        ) {
          Text(if (isBn) "ডিলিট" else "Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingTx = null }) { Text(strings.confirmBoxCancel) }
      },
    )
  }

  deletingWithdrawal?.let { w ->
    AlertDialog(
      onDismissRequest = { deletingWithdrawal = null },
      title = { Text(if (isBn) "উত্তোলন রেকর্ড মুছে ফেলবেন?" else "Delete Withdrawal?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (isBn) "৳${w.amount} উত্তোলনের রেকর্ড মুছে দিলে ব্যালেন্সে পুনরায় যোগ হবে।"
          else "Deleting this ৳${w.amount} withdrawal restores it to your savings balance."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteWithdrawal(w.id)
            deletingWithdrawal = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralError),
        ) {
          Text(if (isBn) "ডিলিট" else "Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingWithdrawal = null }) { Text(strings.confirmBoxCancel) }
      },
    )
  }
}
