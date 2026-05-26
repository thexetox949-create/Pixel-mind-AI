package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history_items")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val toolType: String,
    val originalDataUrl: String, // Can store resource indicator or base64 image data
    val processedDataUrl: String, // Resulting image data/indicator
    val timestamp: Long = System.currentTimeMillis()
)
