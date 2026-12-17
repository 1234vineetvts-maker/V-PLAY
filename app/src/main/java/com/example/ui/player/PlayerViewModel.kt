package com.example.ui.player

import android.app.Application
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import com.example.data.local.VPlayDatabase
import com.example.data.local.VideoItemEntity
import com.example.data.preferences.PlayerPreferences
import com.example.data.preferences.PlayerPreferencesRepository
import com.example.data.repository.MediaLibraryRepository
import com.example.model.AspectMode
import com.example.model.VideoFormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

data class TrackOptionUi(
    val id: String,
    val label: String,
    val detail: String?,
    val isSelected: Boolean,
    val isSupported: Boolean,
    val groupIndex: Int = -1,
    val trackIndex: Int = -1,
    val isAutoOrOff: Boolean = false
)

data class PlayerUiState(
    val currentVideo: VideoItemEntity? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val isLive: Boolean = false,
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectMode: AspectMode = AspectMode.FIT,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val showStatsHud: Boolean = false,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val fps: Float? = null,
    val bitrateKbps: Int? = null,
    val errorMessage: String? = null,
    val videoQualityOptions: List<TrackOptionUi> = emptyList(),
    val audioTrackOptions: List<TrackOptionUi> = emptyList(),
    val subtitleTrackOptions: List<TrackOptionUi> = emptyList(),
    val externalSubtitleUri: String? = null
)

@OptIn(UnstableApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VPlayDatabase.getInstance(application)
    private val repository = MediaLibraryRepository(application, database.videoDao())
    private val preferencesRepo = PlayerPreferencesRepository(application)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _preferences = MutableStateFlow(PlayerPreferences())
    val preferences: StateFlow<PlayerPreferences> = _preferences.asStateFlow()

    private var customHeaders: Map<String, String> = emptyMap()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val requestBuilder = chain.request().newBuilder()
            if (customHeaders.none { it.key.equals("User-Agent", ignoreCase = true) }) {
                requestBuilder.header("User-Agent", "V-PLAY/1.0 (Android; Media3 ExoPlayer)")
            }
            customHeaders.forEach { (key, value) ->
                requestBuilder.header(key, value)
            }
            chain.proceed(requestBuilder.build())
        }
        .build()

    val player: ExoPlayer

    private var loadedUri: String? = null
    private var lastSavedAtMs: Long = 0L

    init {
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)

        val okHttpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        val dataSourceFactory = DefaultDataSource.Factory(application, okHttpDataSourceFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)

        val renderersFactory = DefaultRenderersFactory(application)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_500, 3_500)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        player = ExoPlayer.Builder(application, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (!isPlaying) {
                    persistProgressNow()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _uiState.update {
                    it.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        isEnded = playbackState == Player.STATE_ENDED,
                        isLive = player.isCurrentMediaItemLive,
                        durationMs = player.duration.coerceAtLeast(0L)
                    )
                }
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                    persistProgressNow()
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                _uiState.update {
                    it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                parseTracksAndStats(tracks)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update { it.copy(repeatMode = repeatMode) }
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                _uiState.update { it.copy(playbackSpeed = playbackParameters.speed) }
            }

            override fun onPlayerError(error: PlaybackException) {
                val detail = error.cause?.localizedMessage ?: error.localizedMessage ?: "Unable to play this video source."
                _uiState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "${error.errorCodeName}: $detail"
                    )
                }
            }
        })

        viewModelScope.launch {
            preferencesRepo.preferencesFlow.collect { prefs ->
                _preferences.value = prefs
            }
        }

        viewModelScope.launch {
            while (isActive) {
                if (player.playbackState != Player.STATE_IDLE) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val buf = player.bufferedPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    _uiState.update {
                        it.copy(
                            positionMs = pos,
                            bufferedPositionMs = buf,
                            durationMs = dur,
                            isLive = player.isCurrentMediaItemLive
                        )
                    }
                    val now = System.currentTimeMillis()
                    if (player.isPlaying && now - lastSavedAtMs > 4_000L) {
                        lastSavedAtMs = now
                        persistProgressNow()
                    }
                }
                delay(250L)
            }
        }
    }

    fun loadVideoById(videoId: Long) {
        viewModelScope.launch {
            val video = repository.getById(videoId) ?: return@launch
            loadVideo(video)
        }
    }

    fun loadVideoByUri(uri: String, title: String? = null) {
        viewModelScope.launch {
            val existing = repository.getByUri(uri)
            val entity = existing ?: if (uri.startsWith("http", true) || uri.startsWith("rtsp", true)) {
                repository.saveOrUpdateStream(url = uri, title = title)
            } else {
                repository.importLocalUri(Uri.parse(uri), takePersistable = false)
            }
            loadVideo(entity)
        }
    }

    fun loadVideo(video: VideoItemEntity, forceReload: Boolean = false) {
        if (!forceReload && loadedUri == video.uri && player.playbackState != Player.STATE_IDLE) {
            return
        }
        loadedUri = video.uri

        viewModelScope.launch {
            val prefs = preferencesRepo.preferencesFlow.first()
            customHeaders = video.customHeadersJson?.let { raw ->
                runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
            } ?: emptyMap()

            _uiState.update {
                it.copy(
                    currentVideo = video,
                    aspectMode = prefs.defaultAspectMode,
                    playbackSpeed = prefs.defaultSpeed,
                    errorMessage = null,
                    isEnded = false,
                    externalSubtitleUri = video.subtitleUri
                )
            }

            val mediaItem = buildMediaItem(video, video.subtitleUri)
            val startPosition = if (prefs.autoResume &&
                video.lastPositionMs > 3_000L &&
                (video.durationMs <= 0L || video.lastPositionMs < video.durationMs - 5_000L)
            ) {
                video.lastPositionMs
            } else {
                0L
            }

            player.setMediaItem(mediaItem, startPosition)
            player.setPlaybackSpeed(prefs.defaultSpeed)
            player.prepare()
            player.playWhenReady = true
        }
    }

    fun retryPlayback() {
        val video = _uiState.value.currentVideo ?: return
        loadVideo(video, forceReload = true)
    }

    fun attachExternalSubtitle(subtitleUri: Uri, takePersistable: Boolean = true) {
        val video = _uiState.value.currentVideo ?: return
        viewModelScope.launch {
            if (takePersistable) {
                runCatching {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        subtitleUri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val subUriStr = subtitleUri.toString()
            repository.attachExternalSubtitle(video.uri, subUriStr)
            val resumePos = player.currentPosition.coerceAtLeast(0L)
            val wasPlaying = player.playWhenReady
            val updated = video.copy(subtitleUri = subUriStr)
            _uiState.update {
                it.copy(currentVideo = updated, externalSubtitleUri = subUriStr)
            }
            player.setMediaItem(buildMediaItem(updated, subUriStr), resumePos)
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
            player.prepare()
            player.playWhenReady = wasPlaying
        }
    }

    fun togglePlayPause() {
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.play()
        } else if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun pauseIfPlaying() {
        if (player.isPlaying) {
            player.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = player.duration
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(player.currentPosition + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun cycleAspectMode() {
        val modes = AspectMode.entries
        val next = modes[(modes.indexOf(_uiState.value.aspectMode) + 1) % modes.size]
        _uiState.update { it.copy(aspectMode = next) }
    }

    fun setAspectMode(mode: AspectMode) {
        _uiState.update { it.copy(aspectMode = mode) }
    }

    fun cycleRepeatMode() {
        val next = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
    }

    fun toggleMute() {
        val currentlyMuted = _uiState.value.isMuted
        player.volume = if (currentlyMuted) 1f else 0f
        _uiState.update { it.copy(isMuted = !currentlyMuted) }
    }

    fun toggleLock() {
        _uiState.update { it.copy(isLocked = !it.isLocked) }
    }

    fun toggleStatsHud() {
        _uiState.update { it.copy(showStatsHud = !it.showStatsHud) }
    }

    fun selectVideoQuality(option: TrackOptionUi) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option.isAutoOrOff) {
            builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        } else {
            val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        }
        player.trackSelectionParameters = builder.build()
    }

    fun selectAudioTrack(option: TrackOptionUi) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option.isAutoOrOff) {
            builder.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        } else {
            val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        }
        player.trackSelectionParameters = builder.build()
    }

    fun selectSubtitleTrack(option: TrackOptionUi) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option.isAutoOrOff) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        }
        player.trackSelectionParameters = builder.build()
    }

    private fun buildMediaItem(video: VideoItemEntity, subtitleUri: String?): MediaItem {
        val builder = MediaItem.Builder()
            .setUri(video.uri)
            .setMediaId(video.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(video.title)
                    .setSubtitle(video.formatLabel)
                    .build()
            )

        VideoFormatUtils.inferMedia3MimeType(video.uri, video.mimeType)?.let {
            builder.setMimeType(it)
        }

        if (!subtitleUri.isNullOrBlank()) {
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUri))
                .setMimeType(VideoFormatUtils.inferSubtitleMimeType(subtitleUri))
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .setLabel("External Subtitle")
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }

        return builder.build()
    }

    private fun parseTracksAndStats(tracks: Tracks) {
        val videoOptions = mutableListOf<TrackOptionUi>()
        val audioOptions = mutableListOf<TrackOptionUi>()
        val subtitleOptions = mutableListOf<TrackOptionUi>()

        var activeVideoCodec: String? = null
        var activeAudioCodec: String? = null
        var activeFps: Float? = null
        var activeBitrateKbps: Int? = null

        val isSubtitleDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        val hasVideoOverride = player.trackSelectionParameters.overrides.values.any { it.type == C.TRACK_TYPE_VIDEO }

        tracks.groups.forEachIndexed { groupIdx, group ->
            val mediaGroup: TrackGroup = group.mediaTrackGroup
            when (group.type) {
                C.TRACK_TYPE_VIDEO -> {
                    for (i in 0 until mediaGroup.length) {
                        val format = mediaGroup.getFormat(i)
                        val isSelected = group.isTrackSelected(i)
                        val isSupported = group.isTrackSupported(i)
                        if (isSelected) {
                            activeVideoCodec = format.codecs ?: format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.ROOT)
                            if (format.frameRate > 0f) activeFps = format.frameRate
                            if (format.bitrate > 0) activeBitrateKbps = format.bitrate / 1000
                        }
                        val res = if (format.height > 0) "${format.height}p" else "Track ${i + 1}"
                        val bitrate = if (format.bitrate > 0) String.format(Locale.US, "%.1f Mbps", format.bitrate / 1_000_000f) else null
                        val fpsStr = if (format.frameRate > 0f) "${format.frameRate.toInt()} fps" else null
                        val detail = listOfNotNull(bitrate, fpsStr, format.codecs).joinToString(" • ").ifBlank { null }
                        videoOptions.add(
                            TrackOptionUi(
                                id = "v_${groupIdx}_$i",
                                label = res,
                                detail = detail,
                                isSelected = hasVideoOverride && isSelected,
                                isSupported = isSupported,
                                groupIndex = groupIdx,
                                trackIndex = i
                            )
                        )
                    }
                }

                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until mediaGroup.length) {
                        val format = mediaGroup.getFormat(i)
                        val isSelected = group.isTrackSelected(i)
                        val isSupported = group.isTrackSupported(i)
                        if (isSelected) {
                            activeAudioCodec = format.codecs ?: format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.ROOT)
                        }
                        val langName = format.language?.let { Locale.forLanguageTag(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() && it != "und" }
                            ?: format.label
                            ?: "Audio ${audioOptions.size + 1}"
                        val channels = if (format.channelCount > 0) "${format.channelCount}ch" else null
                        val codec = format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.ROOT)
                        val detail = listOfNotNull(channels, codec).joinToString(" • ").ifBlank { null }
                        audioOptions.add(
                            TrackOptionUi(
                                id = "a_${groupIdx}_$i",
                                label = langName,
                                detail = detail,
                                isSelected = isSelected,
                                isSupported = isSupported,
                                groupIndex = groupIdx,
                                trackIndex = i
                            )
                        )
                    }
                }

                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until mediaGroup.length) {
                        val format = mediaGroup.getFormat(i)
                        val isSelected = !isSubtitleDisabled && group.isTrackSelected(i)
                        val isSupported = group.isTrackSupported(i)
                        val label = format.label
                            ?: format.language?.let { Locale.forLanguageTag(it).displayLanguage }
                                ?.takeIf { it.isNotBlank() && it != "und" }
                            ?: "Subtitle ${subtitleOptions.size + 1}"
                        val detail = format.sampleMimeType?.substringAfter('/')?.uppercase(Locale.ROOT)
                        subtitleOptions.add(
                            TrackOptionUi(
                                id = "s_${groupIdx}_$i",
                                label = label,
                                detail = detail,
                                isSelected = isSelected,
                                isSupported = isSupported,
                                groupIndex = groupIdx,
                                trackIndex = i
                            )
                        )
                    }
                }
            }
        }

        val finalVideo = if (videoOptions.isNotEmpty()) {
            listOf(
                TrackOptionUi(
                    id = "v_auto",
                    label = "Auto (Adaptive)",
                    detail = "Best quality for connection & screen",
                    isSelected = !hasVideoOverride,
                    isSupported = true,
                    isAutoOrOff = true
                )
            ) + videoOptions.distinctBy { "${it.label}_${it.detail}" }
        } else {
            emptyList()
        }

        val finalSubs = listOf(
            TrackOptionUi(
                id = "s_off",
                label = "Off",
                detail = "Hide captions & subtitles",
                isSelected = isSubtitleDisabled || subtitleOptions.none { it.isSelected },
                isSupported = true,
                isAutoOrOff = true
            )
        ) + subtitleOptions

        _uiState.update {
            it.copy(
                videoCodec = activeVideoCodec,
                audioCodec = activeAudioCodec,
                fps = activeFps,
                bitrateKbps = activeBitrateKbps,
                videoQualityOptions = finalVideo,
                audioTrackOptions = audioOptions,
                subtitleTrackOptions = finalSubs
            )
        }
    }

    fun persistProgressNow() {
        val current = _uiState.value.currentVideo ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(0L)
        val height = _uiState.value.videoHeight
        val resLabel = when {
            height >= 2160 -> "4K"
            height >= 1440 -> "1440p"
            height > 0 -> "${height}p"
            else -> null
        }
        viewModelScope.launch {
            repository.updatePlaybackProgress(
                uri = current.uri,
                positionMs = pos,
                durationMs = dur,
                resolutionLabel = resLabel
            )
        }
    }

    override fun onCleared() {
        persistProgressNow()
        player.release()
        super.onCleared()
    }
}
