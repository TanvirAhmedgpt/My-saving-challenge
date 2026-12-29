package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    ChallengeEntity::class,
    TransactionEntity::class,
    ChallengeNumberEntity::class,
    AiMessageEntity::class,
    AiMemoryEntity::class,
    IncomeEntity::class,
    ExpenseEntity::class,
    CustomCategoryEntity::class,
    MonthlyBudgetEntity::class,
    WithdrawalEntity::class,
  ],
  version = 4,
  exportSchema = false,
)
abstract class SavingsDatabase : RoomDatabase() {
  abstract fun savingsDao(): SavingsDao
  abstract fun aiDao(): AiDao
  abstract fun financeDao(): FinanceDao
  abstract fun withdrawalDao(): WithdrawalDao

  companion object {
    @Volatile private var INSTANCE: SavingsDatabase? = null

    /**
     * Non-destructive migration preserving all existing challenges, transactions, and 365-day boxes.
     */
    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ai_messages` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `role` TEXT NOT NULL,
              `text` TEXT NOT NULL,
              `timestamp` INTEGER NOT NULL,
              `dateKey` TEXT NOT NULL,
              `contextTag` TEXT NOT NULL,
              `isError` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_ai_messages_timestamp` ON `ai_messages` (`timestamp`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_ai_messages_dateKey` ON `ai_messages` (`dateKey`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ai_memories` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `category` TEXT NOT NULL,
              `content` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_ai_memories_category` ON `ai_memories` (`category`)"
          )
        }
      }

    /**
     * Non-destructive migration v2 -> v3 adding Income, Expense, Custom Category, and Monthly Budget tables.
     */
    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `incomes` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `syncId` TEXT NOT NULL,
              `amount` INTEGER NOT NULL,
              `categoryId` TEXT NOT NULL,
              `dateKey` TEXT NOT NULL,
              `timestamp` INTEGER NOT NULL,
              `note` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              `isDeleted` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_incomes_dateKey` ON `incomes` (`dateKey`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_incomes_categoryId` ON `incomes` (`categoryId`)")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `expenses` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `syncId` TEXT NOT NULL,
              `amount` INTEGER NOT NULL,
              `categoryId` TEXT NOT NULL,
              `paymentMethodId` TEXT NOT NULL,
              `dateKey` TEXT NOT NULL,
              `timestamp` INTEGER NOT NULL,
              `note` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              `isDeleted` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_dateKey` ON `expenses` (`dateKey`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_categoryId` ON `expenses` (`categoryId`)")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_categories` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `type` TEXT NOT NULL,
              `name` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_custom_categories_type` ON `custom_categories` (`type`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `monthly_budgets` (
              `monthKey` TEXT NOT NULL,
              `categoryId` TEXT NOT NULL,
              `limitAmount` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`monthKey`, `categoryId`)
            )
            """.trimIndent()
          )
        }
      }

    /**
     * Non-destructive migration v3 -> v4 adding confirmed savings withdrawals table.
     */
    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `withdrawals` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `syncId` TEXT NOT NULL,
              `challengeId` INTEGER NOT NULL,
              `amount` INTEGER NOT NULL,
              `reason` TEXT NOT NULL,
              `classificationId` TEXT NOT NULL,
              `aiRecommendation` TEXT NOT NULL,
              `userConfirmationStatus` TEXT NOT NULL,
              `balanceBefore` INTEGER NOT NULL,
              `balanceAfter` INTEGER NOT NULL,
              `dateKey` TEXT NOT NULL,
              `timestamp` INTEGER NOT NULL,
              `isDeleted` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_withdrawals_challengeId` ON `withdrawals` (`challengeId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_withdrawals_dateKey` ON `withdrawals` (`dateKey`)"
          )
        }
      }

    fun getInstance(context: Context): SavingsDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                SavingsDatabase::class.java,
                "my_savings_challenge.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
