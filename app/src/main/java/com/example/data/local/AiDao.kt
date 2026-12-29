package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AiDao {
  @Query("SELECT * FROM ai_messages ORDER BY timestamp ASC, id ASC")
  fun observeMessages(): Flow<List<AiMessageEntity>>

  @Query("SELECT * FROM ai_messages ORDER BY timestamp ASC, id ASC")
  suspend fun getMessagesOnce(): List<AiMessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: AiMessageEntity): Long

  @Query("DELETE FROM ai_messages")
  suspend fun clearMessages()

  @Query("SELECT * FROM ai_memories ORDER BY updatedAt DESC, id DESC")
  fun observeMemories(): Flow<List<AiMemoryEntity>>

  @Query("SELECT * FROM ai_memories ORDER BY updatedAt DESC, id DESC")
  suspend fun getMemoriesOnce(): List<AiMemoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMemory(memory: AiMemoryEntity): Long

  @Update
  suspend fun updateMemory(memory: AiMemoryEntity)

  @Query("DELETE FROM ai_memories WHERE id = :id")
  suspend fun deleteMemoryById(id: Long)

  @Query("DELETE FROM ai_memories")
  suspend fun clearMemories()
}
