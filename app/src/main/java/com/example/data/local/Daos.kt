package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsDao {
  @Query("SELECT * FROM challenges WHERE isDeleted = 0 ORDER BY createdAt ASC")
  fun observeChallenges(): Flow<List<ChallengeEntity>>

  @Query("SELECT * FROM challenges WHERE isDeleted = 0 ORDER BY createdAt ASC")
  suspend fun getChallengesOnce(): List<ChallengeEntity>

  @Query("SELECT * FROM challenges WHERE id = :id LIMIT 1")
  suspend fun getChallengeById(id: Long): ChallengeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertChallenge(challenge: ChallengeEntity): Long

  @Update
  suspend fun updateChallenge(challenge: ChallengeEntity)

  @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY timestamp DESC")
  fun observeAllTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY timestamp DESC")
  suspend fun getAllTransactionsOnce(): List<TransactionEntity>

  @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
  suspend fun getTransactionById(id: Long): TransactionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(transaction: TransactionEntity): Long

  @Update
  suspend fun updateTransaction(transaction: TransactionEntity)

  @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
  suspend fun softDeleteTransaction(id: Long, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM transactions WHERE challengeId = :challengeId")
  suspend fun deleteTransactionsForChallenge(challengeId: Long)

  @Query("SELECT * FROM challenge_numbers ORDER BY dayNumber ASC")
  fun observeAllChallengeNumbers(): Flow<List<ChallengeNumberEntity>>

  @Query("SELECT * FROM challenge_numbers ORDER BY dayNumber ASC")
  suspend fun getAllChallengeNumbersOnce(): List<ChallengeNumberEntity>

  @Query(
    "SELECT * FROM challenge_numbers WHERE challengeId = :challengeId AND dayNumber = :dayNumber LIMIT 1"
  )
  suspend fun getChallengeNumber(challengeId: Long, dayNumber: Int): ChallengeNumberEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertChallengeNumber(entry: ChallengeNumberEntity)

  @Query("DELETE FROM challenge_numbers WHERE transactionId = :transactionId")
  suspend fun deleteChallengeNumberByTransaction(transactionId: Long)

  @Query("DELETE FROM challenge_numbers WHERE challengeId = :challengeId")
  suspend fun deleteChallengeNumbersForChallenge(challengeId: Long)

  @Query("DELETE FROM challenge_numbers")
  suspend fun clearAllChallengeNumbers()

  @Query("DELETE FROM transactions")
  suspend fun clearAllTransactions()

  @Query("DELETE FROM challenges")
  suspend fun clearAllChallenges()
}
