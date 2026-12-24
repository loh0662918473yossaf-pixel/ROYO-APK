package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_memory")
data class SavedMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceApp: String,
    val queryContext: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
