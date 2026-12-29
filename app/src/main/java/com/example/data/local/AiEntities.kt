package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "ai_messages",
  indices = [Index(value = ["timestamp"]), Index(value = ["dateKey"])],
)
data class AiMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val role: String, // "user" or "model"
  val text: String,
  val timestamp: Long = System.currentTimeMillis(),
  val dateKey: String,
  val contextTag: String = "chat", // "chat", "daily_greeting", "low_savings_check", "skip_today"
  val isError: Boolean = false,
)

@Entity(
  tableName = "ai_memories",
  indices = [Index(value = ["category"])],
)
data class AiMemoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val category: String,
  val content: String,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)
