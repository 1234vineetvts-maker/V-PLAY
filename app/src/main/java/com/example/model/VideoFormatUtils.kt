package com.example.model

import androidx.media3.common.MimeTypes
import java.util.Locale

enum class VideoSourceType {
    LOCAL,
    STREAM
}

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Studio Light"),
    SYSTEM("System")
}

object VideoFormatUtils {

    fun detectFormatLabel(uri: String, displayName: String? = null, mimeType: String? = null): String {
        val candidate = (displayName ?: uri).lowercase(Locale.ROOT)
        val pathOnly = candidate.substringBefore('?').substringBefore('#')
        return when {
            candidate.startsWith("rtsp://") -> "RTSP"
            candidate.startsWith("rtmp://") -> "RTMP"
            pathOnly.endsWith(".m3u8") || mimeType == MimeTypes.APPLICATION_M3U8 -> "HLS"
            pathOnly.endsWith(".mpd") || mimeType == MimeTypes.APPLICATION_MPD -> "DASH"
            pathOnly.endsWith(".ism") || pathOnly.endsWith(".isml") || pathOnly.contains(".ism/manifest") ||
                mimeType == MimeTypes.APPLICATION_SS -> "SS"
            pathOnly.endsWith(".mkv") || mimeType == MimeTypes.VIDEO_MATROSKA -> "MKV"
            pathOnly.endsWith(".webm") || mimeType == MimeTypes.VIDEO_WEBM -> "WEBM"
            pathOnly.endsWith(".mp4") || pathOnly.endsWith(".m4v") || mimeType == MimeTypes.VIDEO_MP4 -> "MP4"
            pathOnly.endsWith(".mov") -> "MOV"
            pathOnly.endsWith(".ts") || pathOnly.endsWith(".m2ts") || mimeType == MimeTypes.VIDEO_MP2T -> "TS"
            pathOnly.endsWith(".flv") || mimeType == MimeTypes.VIDEO_FLV -> "FLV"
            pathOnly.endsWith(".avi") || mimeType == MimeTypes.VIDEO_AVI -> "AVI"
            pathOnly.endsWith(".3gp") || mimeType == MimeTypes.VIDEO_H263 -> "3GP"
            pathOnly.endsWith(".ogv") || pathOnly.endsWith(".ogg") -> "OGG"
            candidate.startsWith("http://") || candidate.startsWith("https://") -> "HTTP"
            else -> "VIDEO"
        }
    }

    fun inferMedia3MimeType(uri: String, storedMimeType: String? = null): String? {
        val lower = uri.lowercase(Locale.ROOT).substringBefore('?').substringBefore('#')
        return when {
            lower.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
            lower.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            lower.endsWith(".ism") || lower.endsWith(".isml") || lower.contains(".ism/manifest") ->
                MimeTypes.APPLICATION_SS
            lower.startsWith("rtsp://") -> MimeTypes.APPLICATION_RTSP
            !storedMimeType.isNullOrBlank() && storedMimeType != "application/octet-stream" -> storedMimeType
            else -> null
        }
    }

    fun inferSubtitleMimeType(uri: String): String {
        val lower = uri.lowercase(Locale.ROOT).substringBefore('?').substringBefore('#')
        return when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ttml") || lower.endsWith(".dfxp") -> MimeTypes.APPLICATION_TTML
            lower.endsWith(".ssa") || lower.endsWith(".ass") -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    fun isValidStreamUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        return lower.startsWith("https://") ||
            lower.startsWith("http://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("udp://") ||
            lower.startsWith("content://") ||
            lower.startsWith("file://")
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun inferTitleFromUrl(url: String): String {
        val clean = url.trim().substringBefore('?').substringBefore('#')
        val lastSegment = clean.substringAfterLast('/')
        return if (lastSegment.isNotBlank() && lastSegment.length > 2) {
            lastSegment.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        } else {
            "Network Stream"
        }
    }
}
