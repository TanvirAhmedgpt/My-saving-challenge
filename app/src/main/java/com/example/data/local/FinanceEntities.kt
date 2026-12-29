package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Daily personal income record (kept strictly separate from savings transfers).
 */
@Entity(
  tableName = "incomes",
  indices = [Index(value = ["dateKey"]), Index(value = ["categoryId"])],
)
data class IncomeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val amount: Int,
  val categoryId: String,
  val dateKey: String, // yyyy-MM-dd
  val timestamp: Long = System.currentTimeMillis(),
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

/**
 * Daily personal expense record (kept strictly separate from savings transfers).
 */
@Entity(
  tableName = "expenses",
  indices = [Index(value = ["dateKey"]), Index(value = ["categoryId"])],
)
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val amount: Int,
  val categoryId: String,
  val paymentMethodId: String = "cash",
  val dateKey: String, // yyyy-MM-dd
  val timestamp: Long = System.currentTimeMillis(),
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

/**
 * User-defined custom income or expense categories.
 */
@Entity(
  tableName = "custom_categories",
  indices = [Index(value = ["type"])],
)
data class CustomCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val type: String, // "expense" or "income"
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Monthly budget limit per expense category (keyed by monthKey yyyy-MM + categoryId).
 */
@Entity(
  tableName = "monthly_budgets",
  primaryKeys = ["monthKey", "categoryId"],
)
data class MonthlyBudgetEntity(
  val monthKey: String, // yyyy-MM
  val categoryId: String,
  val limitAmount: Int,
  val updatedAt: Long = System.currentTimeMillis(),
)
