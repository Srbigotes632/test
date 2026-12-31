package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transcript: String,
    val actionCategory: String,
    val shellCommand: String,
    val responseMessage: String,
    val stdout: String,
    val executionMode: String, // "ROOT", "INTENT", "PREVIEW", "INFO", "ERROR"
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "macros")
data class MacroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerPhrase: String,
    val shellCommand: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)
