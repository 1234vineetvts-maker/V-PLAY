package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.VideoDao
import com.example.data.local.VideoItemEntity
import com.example.model.VideoFormatUtils
import com.example.model.VideoSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SampleStreamPreset(
    val title: String,
    val subtitle: String,
    val url: String,
    val formatLabel: String,
    val resolutionLabel: String
)

class MediaLibraryRepository(
    private val context: Context,
    private val videoDao: VideoDao
) {
    val allVideos: Flow<List<VideoItemEntity>> = videoDao.observeAllVideos()
    val mostRecentPlayed: Flow<VideoItemEntity?> = videoDao.observeMostRecentPlayed()

    val curatedTestStreams: List<SampleStreamPreset> = listOf(
        SampleStreamPreset(
            title = "Tears of Steel (HLS Adaptive)",
            subtitle = "Multi-bitrate adaptive HLS (.m3u8) stream",
            url = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            formatLabel = "HLS",
            resolutionLabel = "1080p"
        ),
        SampleStreamPreset(
            title = "Big Buck Bunny (MP4 Progressive)",
            subtitle = "Blender Foundation 1080p H.264/AAC MP4",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            formatLabel = "MP4",
            resolutionLabel = "1080p"
        ),
        SampleStreamPreset(
            title = "Sintel (HLS Muxed)",
            subtitle = "Apple / Bitdash HLS adaptive stream (.m3u8)",
            url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
            formatLabel = "HLS",
            resolutionLabel = "1080p"
        ),
        SampleStreamPreset(
            title = "Elephants Dream (MP4)",
            subtitle = "Open cinema progressive MP4 stream",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            formatLabel = "MP4",
            resolutionLabel = "720p"
        ),
        SampleStreamPreset(
            title = "Envivio Live/DASH Test",
            subtitle = "MPEG-DASH (.mpd) multi-track adaptive stream",
            url = "https://dash.akamaized.net/envivio/EnvivioDash3/manifest.mpd",
            formatLabel = "DASH",
            resolutionLabel = "1080p"
        )
    )

    suspend fun getById(id: Long): VideoItemEntity? = withContext(Dispatchers.IO) {
        videoDao.getById(id)
    }

    suspend fun getByUri(uri: String): VideoItemEntity? = withContext(Dispatchers.IO) {
        videoDao.getByUri(uri)
    }

    suspend fun importLocalUri(uri: Uri, takePersistable: Boolean): VideoItemEntity = withContext(Dispatchers.IO) {
        if (takePersistable) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        val uriString = uri.toString()
        val existing = videoDao.getByUri(uriString)
        if (existing != null) return@withContext existing

        val resolver = context.contentResolver
        val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
        var displayName: String? = null
        var fileSize = 0L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                        if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
                    }
                }
        }

        var durationMs = 0L
        var resolutionLabel: String? = null
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()
            if (height != null && height > 0) {
                resolutionLabel = when {
                    height >= 2160 -> "4K"
                    height >= 1440 -> "1440p"
                    else -> "${height}p"
                }
            }
        }
        runCatching { retriever.release() }

        val cleanTitle = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
            ?: "Local Video"

        val formatLabel = VideoFormatUtils.detectFormatLabel(uriString, displayName, mimeType)

        val entity = VideoItemEntity(
            uri = uriString,
            title = cleanTitle,
            sourceType = VideoSourceType.LOCAL.name,
            formatLabel = formatLabel,
            mimeType = mimeType,
            durationMs = durationMs,
            fileSizeBytes = fileSize,
            resolutionLabel = resolutionLabel,
            addedAt = System.currentTimeMillis()
        )
        val insertedId = videoDao.upsert(entity)
        entity.copy(id = insertedId)
    }

    suspend fun saveOrUpdateStream(
        url: String,
        title: String?,
        subtitleUrl: String? = null,
        headers: Map<String, String> = emptyMap()
    ): VideoItemEntity = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val existing = videoDao.getByUri(cleanUrl)
        val formatLabel = VideoFormatUtils.detectFormatLabel(cleanUrl)
        val resolvedTitle = title?.trim()?.takeIf { it.isNotBlank() }
            ?: existing?.title
            ?: VideoFormatUtils.inferTitleFromUrl(cleanUrl)
        val headersJson = headers.filterKeys { it.isNotBlank() }
            .filterValues { it.isNotBlank() }
            .takeIf { it.isNotEmpty() }
            ?.let { Json.encodeToString(it) }

        val entity = (existing ?: VideoItemEntity(
            uri = cleanUrl,
            title = resolvedTitle,
            sourceType = VideoSourceType.STREAM.name,
            formatLabel = formatLabel,
            mimeType = VideoFormatUtils.inferMedia3MimeType(cleanUrl)
        )).copy(
            title = resolvedTitle,
            formatLabel = formatLabel,
            subtitleUri = subtitleUrl?.trim()?.takeIf { it.isNotBlank() } ?: existing?.subtitleUri,
            customHeadersJson = headersJson ?: existing?.customHeadersJson
        )
        val id = videoDao.upsert(entity)
        entity.copy(id = if (entity.id != 0L) entity.id else id)
    }

    suspend fun updatePlaybackProgress(
        uri: String,
        positionMs: Long,
        durationMs: Long,
        resolutionLabel: String?
    ) = withContext(Dispatchers.IO) {
        videoDao.updatePlaybackProgress(
            uri = uri,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            resolutionLabel = resolutionLabel,
            lastPlayedAt = System.currentTimeMillis()
        )
    }

    suspend fun attachExternalSubtitle(uri: String, subtitleUri: String?) = withContext(Dispatchers.IO) {
        videoDao.updateSubtitleUri(uri, subtitleUri)
    }

    suspend fun toggleFavorite(item: VideoItemEntity) = withContext(Dispatchers.IO) {
        videoDao.setFavorite(item.id, !item.isFavorite)
    }

    suspend fun deleteItem(id: Long) = withContext(Dispatchers.IO) {
        videoDao.deleteById(id)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        videoDao.clearPlaybackHistory()
    }
}
