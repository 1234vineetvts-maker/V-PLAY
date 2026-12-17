package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ThemeMode
import com.example.ui.main.MainViewModel
import com.example.ui.navigation.VPlayAppShell
import com.example.ui.player.PlayerViewModel
import com.example.ui.theme.VPlayTheme

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val playerViewModel: PlayerViewModel by viewModels()

    private var externalLaunchUri by mutableStateOf<Uri?>(null)
    private var isInPipModeState by mutableStateOf(false)
    private var isPlayerVisible by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            VPlayTheme(
                darkTheme = darkTheme,
                dynamicColor = prefs.dynamicColor
            ) {
                VPlayAppShell(
                    mainViewModel = mainViewModel,
                    playerViewModel = playerViewModel,
                    externalLaunchUri = externalLaunchUri,
                    onExternalLaunchHandled = { externalLaunchUri = null },
                    isInPipMode = isInPipModeState,
                    onEnterPip = { enterVPlayPipMode() },
                    onPlayerVisibilityChanged = { visible -> isPlayerVisible = visible }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                externalLaunchUri = uri
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlayerVisible &&
            mainViewModel.preferences.value.autoEnterPip &&
            playerViewModel.uiState.value.isPlaying
        ) {
            enterVPlayPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
    }

    private fun enterVPlayPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val uiState = playerViewModel.uiState.value
            val ratio = if (uiState.videoWidth > 0 && uiState.videoHeight > 0) {
                val aspect = uiState.videoWidth.toFloat() / uiState.videoHeight.toFloat()
                if (aspect in 0.42f..2.38f) {
                    Rational(uiState.videoWidth, uiState.videoHeight)
                } else {
                    Rational(16, 9)
                }
            } else {
                Rational(16, 9)
            }
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(ratio)
                .build()
            enterPictureInPictureMode(params)
        }
    }
}
