package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM video_items ORDER BY CASE WHEN lastPlayedAt > 0 THEN lastPlayedAt ELSE addedAt END DESC")
    fun observeAllVideos(): Flow<List<VideoItemEntity>>

    @Query("SELECT * FROM video_items WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 1")
    fun observeMostRecentPlayed(): Flow<VideoItemEntity?>

    @Query("SELECT * FROM video_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VideoItemEntity?

    @Query("SELECT * FROM video_items WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): VideoItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VideoItemEntity): Long

    @Query(
        """
        UPDATE video_items 
        SET lastPositionMs = :positionMs, 
            durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END,
            resolutionLabel = COALESCE(:resolutionLabel, resolutionLabel),
            lastPlayedAt = :lastPlayedAt
        WHERE uri = :uri
        """
    )
    suspend fun updatePlaybackProgress(
        uri: String,
        positionMs: Long,
        durationMs: Long,
        resolutionLabel: String?,
        lastPlayedAt: Long
    )

    @Query("UPDATE video_items SET subtitleUri = :subtitleUri WHERE uri = :uri")
    suspend fun updateSubtitleUri(uri: String, subtitleUri: String?)

    @Query("UPDATE video_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM video_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE video_items SET lastPositionMs = 0, lastPlayedAt = 0")
    suspend fun clearPlaybackHistory()
}
