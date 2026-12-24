package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val summary: String,
    val status: String,
    val providerName: String,
    val isPlaceholderAi: Boolean,
    val stepCount: Int,
    val stepsJson: String,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)
