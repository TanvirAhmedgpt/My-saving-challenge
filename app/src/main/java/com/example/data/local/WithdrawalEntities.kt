package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/**
 * Confirmed savings withdrawal record. Kept strictly separate from deposits and ordinary expenses.
 * Only ever inserted after explicit user confirmation on the Withdrawal Confirmation screen.
 */
@Entity(
  tableName = "withdrawals",
  indices = [Index(value = ["challengeId"]), Index(value = ["dateKey"])],
)
data class WithdrawalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val challengeId: Long,
  val amount: Int,
  val reason: String,
  val classificationId: String, // "essential", "important_non_urgent", "optional"
  val aiRecommendation: String,
  val userConfirmationStatus: String, // "confirmed_by_user", "accepted_partial_ai", "overrode_ai_confirmed"
  val balanceBefore: Int,
  val balanceAfter: Int,
  val dateKey: String, // yyyy-MM-dd
  val timestamp: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

@Dao
interface WithdrawalDao {
  @Query("SELECT * FROM withdrawals WHERE isDeleted = 0 ORDER BY timestamp DESC")
  fun observeAllWithdrawals(): Flow<List<WithdrawalEntity>>

  @Query("SELECT * FROM withdrawals WHERE isDeleted = 0 ORDER BY timestamp DESC")
  suspend fun getAllWithdrawalsOnce(): List<WithdrawalEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWithdrawal(withdrawal: WithdrawalEntity): Long

  @Query("UPDATE withdrawals SET isDeleted = 1 WHERE id = :id")
  suspend fun softDeleteWithdrawal(id: Long)

  @Query("DELETE FROM withdrawals WHERE challengeId = :challengeId")
  suspend fun deleteWithdrawalsForChallenge(challengeId: Long)

  @Query("DELETE FROM withdrawals")
  suspend fun clearAllWithdrawals()
}
