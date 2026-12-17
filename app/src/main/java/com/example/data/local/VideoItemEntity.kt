package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "video_items",
    indices = [Index(value = ["uri"], unique = true)]
)
data class VideoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uri: String,
    val title: String,
    val sourceType: String, // "LOCAL" or "STREAM"
    val formatLabel: String,
    val mimeType: String? = null,
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val resolutionLabel: String? = null,
    val isFavorite: Boolean = false,
    val subtitleUri: String? = null,
    val customHeadersJson: String? = null,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)
