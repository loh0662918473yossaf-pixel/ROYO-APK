package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedMemoryDao {
    @Query("SELECT * FROM saved_memory ORDER BY timestamp DESC")
    fun getAllMemories(): Flow<List<SavedMemoryEntity>>

    @Query("SELECT * FROM saved_memory ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 5): List<SavedMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SavedMemoryEntity): Long

    @Query("DELETE FROM saved_memory WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_memory")
    suspend fun clearAll()
}
