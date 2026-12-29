package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
  // --- Incomes ---
  @Query("SELECT * FROM incomes WHERE isDeleted = 0 ORDER BY timestamp DESC")
  fun observeAllIncomes(): Flow<List<IncomeEntity>>

  @Query("SELECT * FROM incomes WHERE isDeleted = 0 ORDER BY timestamp DESC")
  suspend fun getAllIncomesOnce(): List<IncomeEntity>

  @Query("SELECT * FROM incomes WHERE id = :id LIMIT 1")
  suspend fun getIncomeById(id: Long): IncomeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertIncome(income: IncomeEntity): Long

  @Update
  suspend fun updateIncome(income: IncomeEntity)

  @Query("UPDATE incomes SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
  suspend fun softDeleteIncome(id: Long, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM incomes")
  suspend fun clearAllIncomes()

  // --- Expenses ---
  @Query("SELECT * FROM expenses WHERE isDeleted = 0 ORDER BY timestamp DESC")
  fun observeAllExpenses(): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE isDeleted = 0 ORDER BY timestamp DESC")
  suspend fun getAllExpensesOnce(): List<ExpenseEntity>

  @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
  suspend fun getExpenseById(id: Long): ExpenseEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExpense(expense: ExpenseEntity): Long

  @Update
  suspend fun updateExpense(expense: ExpenseEntity)

  @Query("UPDATE expenses SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
  suspend fun softDeleteExpense(id: Long, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM expenses")
  suspend fun clearAllExpenses()

  // --- Custom Categories ---
  @Query("SELECT * FROM custom_categories ORDER BY createdAt ASC")
  fun observeCustomCategories(): Flow<List<CustomCategoryEntity>>

  @Query("SELECT * FROM custom_categories ORDER BY createdAt ASC")
  suspend fun getCustomCategoriesOnce(): List<CustomCategoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomCategory(category: CustomCategoryEntity): Long

  @Query("DELETE FROM custom_categories WHERE id = :id")
  suspend fun deleteCustomCategoryById(id: Long)

  @Query("DELETE FROM custom_categories")
  suspend fun clearAllCustomCategories()

  // --- Monthly Budgets ---
  @Query("SELECT * FROM monthly_budgets ORDER BY monthKey DESC, categoryId ASC")
  fun observeAllBudgets(): Flow<List<MonthlyBudgetEntity>>

  @Query("SELECT * FROM monthly_budgets ORDER BY monthKey DESC, categoryId ASC")
  suspend fun getAllBudgetsOnce(): List<MonthlyBudgetEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBudget(budget: MonthlyBudgetEntity)

  @Query("DELETE FROM monthly_budgets WHERE monthKey = :monthKey AND categoryId = :categoryId")
  suspend fun deleteBudget(monthKey: String, categoryId: String)

  @Query("DELETE FROM monthly_budgets")
  suspend fun clearAllBudgets()
}
