package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val VPlayDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = CyanOnPrimary,
    primaryContainer = CyanMuted,
    onPrimaryContainer = CyanLight,
    secondary = CinemaCoral,
    onSecondary = CoralOnSecondary,
    secondaryContainer = CoralMuted,
    onSecondaryContainer = CoralLight,
    tertiary = AuroraViolet,
    onTertiary = Color(0xFF140933),
    tertiaryContainer = VioletMuted,
    onTertiaryContainer = Color(0xFFE6DDFF),
    background = VoidBlack,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = ElevatedGlass,
    surfaceContainerHighest = Color(0xFF253044),
    outline = OutlineSubtle,
    outlineVariant = Color(0xFF1D2433),
    error = ErrorCrimson,
    onError = Color(0xFF2E000A)
)

private val VPlayLightColorScheme = lightColorScheme(
    primary = StudioCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCBF5FC),
    onPrimaryContainer = Color(0xFF002026),
    secondary = StudioCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBD2),
    onSecondaryContainer = Color(0xFF3C0A00),
    tertiary = Color(0xFF5D3FD3),
    onTertiary = Color.White,
    background = StudioSnow,
    onBackground = TextPrimaryLight,
    surface = StudioWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = StudioCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = StudioSnow,
    surfaceContainer = StudioWhite,
    surfaceContainerHigh = StudioCard,
    outline = Color(0xFFCFD8E6),
    outlineVariant = Color(0xFFE3E8F2),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

val VPlayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VPlayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> VPlayDarkColorScheme
        else -> VPlayLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VPlayTypography,
        shapes = VPlayShapes,
        content = content
    )
}
