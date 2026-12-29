package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Cloud-sync-ready Challenge Entity (includes syncId, updatedAt, isDeleted for future backend sync).
 */
@Entity(tableName = "challenges")
data class ChallengeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val title: String,
  val methodId: String,
  val targetAmount: Int,
  val targetDays: Int,
  val statusId: String = "active",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

/**
 * Cloud-sync-ready Savings Transaction Entity.
 */
@Entity(
  tableName = "transactions",
  indices = [Index(value = ["challengeId"]), Index(value = ["dateKey"])],
)
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val challengeId: Long,
  val amount: Int,
  val availableAmountAtSave: Int = 0,
  val methodId: String,
  val note: String = "",
  val statusId: String = "completed",
  val challengeDayNumber: Int? = null,
  val dateKey: String, // yyyy-MM-dd
  val timestamp: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

/**
 * Completed numbers (1..365) for the 365-Day Money Challenge, keyed per challenge.
 */
@Entity(
  tableName = "challenge_numbers",
  primaryKeys = ["challengeId", "dayNumber"],
)
data class ChallengeNumberEntity(
  val challengeId: Long,
  val dayNumber: Int,
  val transactionId: Long,
  val completedAt: Long = System.currentTimeMillis(),
  val syncId: String = UUID.randomUUID().toString(),
)
