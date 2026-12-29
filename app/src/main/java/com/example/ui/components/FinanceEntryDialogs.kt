package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.domain.AppLanguage
import com.example.domain.ExpenseCategory
import com.example.domain.IncomeCategory
import com.example.domain.PaymentMethod
import com.example.domain.SmartSavingsEngine
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomeEntryDialog(
  initial: IncomeEntity? = null,
  defaultDateKey: String = SmartSavingsEngine.todayDateKey(),
  customCategories: List<CustomCategoryEntity>,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (amount: Int, categoryId: String, dateKey: String, note: String) -> Unit,
  onAddCustomCategory: (String) -> Unit,
) {
  val isBn = language == AppLanguage.BN
  var amountText by remember(initial) { mutableStateOf(initial?.amount?.toString() ?: "") }
  var selectedCatId by remember(initial) { mutableStateOf(initial?.categoryId ?: IncomeCategory.SALARY.id) }
  var dateKey by remember(initial) { mutableStateOf(initial?.dateKey ?: defaultDateKey) }
  var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
  var showNewCat by remember { mutableStateOf(false) }

  val customIncomeCats = customCategories.filter { it.type == "income" }
  val parsedAmount = amountText.trim().toIntOrNull() ?: 0

  if (showNewCat) {
    CustomCategoryDialog(
      title = if (isBn) "নতুন আয়ের ক্যাটাগরি" else "New Income Category",
      onDismiss = { showNewCat = false },
      onAdd = { name ->
        onAddCustomCategory(name)
        showNewCat = false
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (initial == null) {
            if (isBn) "দৈনিক আয় যোগ করুন" else "Add Daily Income"
          } else {
            if (isBn) "আয়ের তথ্য এডিট করুন" else "Edit Income"
          },
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter(Char::isDigit) },
          label = { Text(if (isBn) "আয়ের পরিমাণ (৳)" else "Income Amount (৳)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("income_amount_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(500, 1000, 2000, 5000).forEach { quick ->
            FilterChip(
              selected = parsedAmount == quick,
              onClick = { amountText = quick.toString() },
              label = { Text("৳$quick") },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isBn) "আয়ের উৎস" else "Income Source",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          TextButton(onClick = { showNewCat = true }) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(2.dp))
            Text(if (isBn) "কাস্টম" else "Custom")
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IncomeCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCatId == cat.id,
              onClick = { selectedCatId = cat.id },
              label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
            )
          }
          customIncomeCats.forEach { custom ->
            val key = "custom_${custom.id}"
            FilterChip(
              selected = selectedCatId == key,
              onClick = { selectedCatId = key },
              label = { Text(custom.name) },
            )
          }
        }

        OutlinedTextField(
          value = dateKey,
          onValueChange = { dateKey = it },
          label = { Text(if (isBn) "তারিখ (yyyy-MM-dd)" else "Date (yyyy-MM-dd)") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Optional Note") },
          maxLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        enabled = parsedAmount > 0 && dateKey.matches(Regex("\\d{4}-\\d{2}-\\d{2}")),
        onClick = { onSave(parsedAmount, selectedCatId, dateKey, note) },
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        modifier = Modifier.testTag("save_income_btn"),
      ) {
        Text(if (isBn) "সেভ করুন" else "Save", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseEntryDialog(
  initial: ExpenseEntity? = null,
  defaultDateKey: String = SmartSavingsEngine.todayDateKey(),
  customCategories: List<CustomCategoryEntity>,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (amount: Int, categoryId: String, paymentMethodId: String, dateKey: String, note: String) -> Unit,
  onAddCustomCategory: (String) -> Unit,
) {
  val isBn = language == AppLanguage.BN
  var amountText by remember(initial) { mutableStateOf(initial?.amount?.toString() ?: "") }
  var selectedCatId by remember(initial) { mutableStateOf(initial?.categoryId ?: ExpenseCategory.FOOD.id) }
  var paymentMethodId by remember(initial) { mutableStateOf(initial?.paymentMethodId ?: PaymentMethod.CASH.id) }
  var dateKey by remember(initial) { mutableStateOf(initial?.dateKey ?: defaultDateKey) }
  var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
  var showNewCat by remember { mutableStateOf(false) }

  val customExpenseCats = customCategories.filter { it.type == "expense" }
  val parsedAmount = amountText.trim().toIntOrNull() ?: 0

  if (showNewCat) {
    CustomCategoryDialog(
      title = if (isBn) "নতুন খরচের ক্যাটাগরি" else "New Expense Category",
      onDismiss = { showNewCat = false },
      onAdd = { name ->
        onAddCustomCategory(name)
        showNewCat = false
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(
          text =
            if (initial == null) {
              if (isBn) "দৈনিক খরচ যোগ করুন" else "Add Daily Expense"
            } else {
              if (isBn) "খরচের তথ্য এডিট করুন" else "Edit Expense"
            },
          fontWeight = FontWeight.Bold,
        )
        Text(
          text =
            if (isBn) "আজকে কোথায় কত টাকা খরচ করেছেন?" else "Where and how much did you spend today?",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter(Char::isDigit) },
          label = { Text(if (isBn) "খরচের পরিমাণ (৳)" else "Expense Amount (৳)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(50, 100, 200, 500, 1000).forEach { quick ->
            FilterChip(
              selected = parsedAmount == quick,
              onClick = { amountText = quick.toString() },
              label = { Text("৳$quick") },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isBn) "খরচের খাত" else "Category",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          TextButton(onClick = { showNewCat = true }) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(2.dp))
            Text(if (isBn) "কাস্টম" else "Custom")
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ExpenseCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCatId == cat.id,
              onClick = { selectedCatId = cat.id },
              label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
            )
          }
          customExpenseCats.forEach { custom ->
            val key = "custom_${custom.id}"
            FilterChip(
              selected = selectedCatId == key,
              onClick = { selectedCatId = key },
              label = { Text(custom.name) },
            )
          }
        }

        Text(
          text = if (isBn) "পেমেন্ট মাধ্যম" else "Payment Method",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PaymentMethod.entries.forEach { pm ->
            FilterChip(
              selected = paymentMethodId == pm.id,
              onClick = { paymentMethodId = pm.id },
              label = { Text(if (isBn) pm.labelBn else pm.labelEn) },
            )
          }
        }

        OutlinedTextField(
          value = dateKey,
          onValueChange = { dateKey = it },
          label = { Text(if (isBn) "তারিখ (yyyy-MM-dd)" else "Date (yyyy-MM-dd)") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(if (isBn) "বিবরণ / নোট" else "Description / Note") },
          maxLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        enabled = parsedAmount > 0 && dateKey.matches(Regex("\\d{4}-\\d{2}-\\d{2}")),
        onClick = { onSave(parsedAmount, selectedCatId, paymentMethodId, dateKey, note) },
        colors = ButtonDefaults.buttonColors(containerColor = CoralError),
        modifier = Modifier.testTag("save_expense_btn"),
      ) {
        Text(if (isBn) "খরচ সেভ করুন" else "Save Expense", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
    },
  )
}

@Composable
fun CustomCategoryDialog(
  title: String,
  onDismiss: () -> Unit,
  onAdd: (String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("ক্যাটাগরির নাম") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(enabled = name.isNotBlank(), onClick = { onAdd(name.trim()) }) {
        Text("যোগ করুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun OpeningBalanceDialog(
  currentBalance: Int,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (Int) -> Unit,
) {
  val isBn = language == AppLanguage.BN
  var text by remember { mutableStateOf(if (currentBalance > 0) currentBalance.toString() else "") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (isBn) "শুরুর ব্যালেন্স (Opening Balance)" else "Opening Balance",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text =
            if (isBn) "অবশিষ্ট ব্যালেন্স = শুরুর ব্যালেন্স + আয় − খরচ − নিশ্চিত সঞ্চয়"
            else "Available Balance = Opening Balance + Income − Expenses − Confirmed Savings",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = text,
          onValueChange = { text = it.filter(Char::isDigit) },
          label = { Text("৳") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(text.toIntOrNull() ?: 0) }) {
        Text(if (isBn) "সেভ করুন" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
    },
  )
}

@Composable
fun BudgetLimitDialog(
  categoryLabel: String,
  currentLimit: Int,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (Int) -> Unit,
) {
  val isBn = language == AppLanguage.BN
  var limitText by remember { mutableStateOf(if (currentLimit > 0) currentLimit.toString() else "") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("$categoryLabel — মাসিক বাজেট", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.padding(top = 4.dp)) {
        OutlinedTextField(
          value = limitText,
          onValueChange = { limitText = it.filter(Char::isDigit) },
          label = { Text(if (isBn) "বাজেট সীমা (৳)" else "Budget Limit (৳)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isBn) "০ দিলে এই খাতের বাজেট সীমা মুছে যাবে।" else "Set 0 to remove this budget limit.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(limitText.toIntOrNull() ?: 0) }) {
        Text(if (isBn) "সেভ করুন" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
    },
  )
}
