package com.novachat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.novachat.model.NovaThemeMode

val LocalNovaColors = staticCompositionLocalOf { LightsOutNovaColors }
val LocalReducedMotion = staticCompositionLocalOf { false }

object NovaTheme {
    val colors: NovaColors
        @Composable get() = LocalNovaColors.current

    val reducedMotion: Boolean
        @Composable get() = LocalReducedMotion.current
}

@Composable
fun NovaChatTheme(
    themeMode: NovaThemeMode = NovaThemeMode.LIGHTS_OUT,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val novaColors = when (themeMode) {
        NovaThemeMode.LIGHTS_OUT -> LightsOutNovaColors
        NovaThemeMode.INK_DARK -> InkDarkNovaColors
        NovaThemeMode.WARM_CERAMIC -> WarmCeramicNovaColors
    }

    val materialScheme = if (novaColors.isDark) {
        darkColorScheme(
            primary = novaColors.accent,
            onPrimary = Color.White,
            background = novaColors.canvas,
            onBackground = novaColors.text1,
            surface = novaColors.surface1,
            onSurface = novaColors.text1,
            surfaceVariant = novaColors.surface2,
            onSurfaceVariant = novaColors.text2,
            outline = novaColors.borderStrong,
            error = novaColors.coral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = novaColors.accent,
            onPrimary = Color.White,
            background = novaColors.canvas,
            onBackground = novaColors.text1,
            surface = novaColors.surface1,
            onSurface = novaColors.text1,
            surfaceVariant = novaColors.surface2,
            onSurfaceVariant = novaColors.text2,
            outline = novaColors.borderStrong,
            error = novaColors.coral,
            onError = Color.White
        )
    }

    CompositionLocalProvider(
        LocalNovaColors provides novaColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = NovaTypography,
            content = content
        )
    }
}
