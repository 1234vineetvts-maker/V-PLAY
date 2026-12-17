package com.example

import androidx.media3.common.MimeTypes
import com.example.model.VideoFormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFormatUtilsTest {

    @Test
    fun detectFormatLabel_identifiesLocalAndStreamingFormats() {
        assertEquals("HLS", VideoFormatUtils.detectFormatLabel("https://example.com/live/master.m3u8?token=abc"))
        assertEquals("DASH", VideoFormatUtils.detectFormatLabel("https://example.com/vod/manifest.mpd"))
        assertEquals("RTSP", VideoFormatUtils.detectFormatLabel("rtsp://192.168.1.50:554/stream1"))
        assertEquals("SS", VideoFormatUtils.detectFormatLabel("https://example.com/video.ism/Manifest"))
        assertEquals("MKV", VideoFormatUtils.detectFormatLabel("content://media/external/123", "movie.sample.mkv"))
        assertEquals("MP4", VideoFormatUtils.detectFormatLabel("file:///sdcard/video.mp4"))
        assertEquals("WEBM", VideoFormatUtils.detectFormatLabel("https://cdn.example.com/clip.webm"))
        assertEquals("FLV", VideoFormatUtils.detectFormatLabel("file:///sdcard/archive.flv"))
        assertEquals("TS", VideoFormatUtils.detectFormatLabel("file:///sdcard/broadcast.m2ts"))
    }

    @Test
    fun inferMimeTypes_mapsAdaptiveStreamsAndSubtitlesCorrectly() {
        assertEquals(MimeTypes.APPLICATION_M3U8, VideoFormatUtils.inferMedia3MimeType("https://cdn.test/index.m3u8"))
        assertEquals(MimeTypes.APPLICATION_MPD, VideoFormatUtils.inferMedia3MimeType("https://cdn.test/stream.mpd"))
        assertEquals(MimeTypes.TEXT_VTT, VideoFormatUtils.inferSubtitleMimeType("https://cdn.test/captions.vtt"))
        assertEquals(MimeTypes.APPLICATION_SUBRIP, VideoFormatUtils.inferSubtitleMimeType("file:///subs/movie.srt"))
        assertEquals(MimeTypes.TEXT_SSA, VideoFormatUtils.inferSubtitleMimeType("file:///subs/anime.ass"))
    }

    @Test
    fun isValidStreamUrl_acceptsSupportedProtocolsAndRejectsInvalid() {
        assertTrue(VideoFormatUtils.isValidStreamUrl("https://example.com/stream.m3u8"))
        assertTrue(VideoFormatUtils.isValidStreamUrl("http://192.168.0.10/video.mkv"))
        assertTrue(VideoFormatUtils.isValidStreamUrl("rtsp://camera.local/live"))
        assertFalse(VideoFormatUtils.isValidStreamUrl(""))
        assertFalse(VideoFormatUtils.isValidStreamUrl("not a url"))
        assertFalse(VideoFormatUtils.isValidStreamUrl("ftp://example.com/file.mp4"))
    }

    @Test
    fun formatDuration_formatsMinutesAndHoursCorrectly() {
        assertEquals("00:00", VideoFormatUtils.formatDuration(0L))
        assertEquals("01:05", VideoFormatUtils.formatDuration(65_000L))
        assertEquals("1:02:03", VideoFormatUtils.formatDuration(3_723_000L))
    }
}
