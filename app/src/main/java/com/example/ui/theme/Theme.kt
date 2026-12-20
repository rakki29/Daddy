package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

private val StadiumDarkColorScheme = darkColorScheme(
    primary = StadiumEmerald,
    onPrimary = OnStadiumEmerald,
    primaryContainer = StadiumEmeraldContainer,
    onPrimaryContainer = StadiumEmerald,
    secondary = FavoriteAmber,
    onSecondary = StadiumObsidian,
    tertiary = LivePulseRed,
    onTertiary = StadiumTextPrimary,
    background = StadiumObsidian,
    onBackground = StadiumTextPrimary,
    surface = StadiumSurface,
    onSurface = StadiumTextPrimary,
    surfaceVariant = StadiumSurfaceHigh,
    onSurfaceVariant = StadiumTextSecondary,
    surfaceContainerLowest = StadiumObsidian,
    surfaceContainerLow = StadiumSurface,
    surfaceContainer = StadiumSurfaceHigh,
    surfaceContainerHigh = StadiumSurfaceHighest,
    surfaceContainerHighest = StadiumSurfaceHighest,
    outline = StadiumOutline,
    outlineVariant = StadiumOutlineSubtle,
    error = LivePulseRed,
    errorContainer = LivePulseRedContainer,
    onError = StadiumTextPrimary,
)

private val CrispLightColorScheme = lightColorScheme(
    primary = LightEmerald,
    onPrimary = OnLightEmerald,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = LightEmerald,
    secondary = FavoriteAmber,
    onSecondary = LightTextPrimary,
    tertiary = LivePulseRed,
    onTertiary = OnLightEmerald,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightSurfaceHighest,
    error = LivePulseRed,
    onError = OnLightEmerald,
)

@Composable
fun MalaebLiveTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) StadiumDarkColorScheme else CrispLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
