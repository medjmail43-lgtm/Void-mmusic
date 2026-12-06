package com.voidmusic.player.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.voidmusic.player.domain.model.VoidThemePreset

@Composable
fun VoidMusicTheme(
    themePreset: VoidThemePreset,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val isLight = themePreset == VoidThemePreset.LIGHT

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            primaryContainer = accentColor.copy(alpha = 0.14f),
            onPrimaryContainer = accentColor,
            secondary = PhonkCrimson,
            onSecondary = Color.White,
            background = VoidLightBg,
            onBackground = VoidLightTextPrimary,
            surface = VoidLightSurface,
            onSurface = VoidLightTextPrimary,
            surfaceVariant = VoidLightElevated,
            onSurfaceVariant = VoidLightTextSecondary,
            outline = VoidLightOutline,
            error = PhonkCrimson,
            onError = Color.White
        )
    } else {
        val (bg, surf, elevated) = when (themePreset) {
            VoidThemePreset.PURPLE_NEON -> Triple(VoidPurpleBg, VoidPurpleSurface, VoidPurpleElevated)
            VoidThemePreset.CRIMSON_NIGHT -> Triple(VoidCrimsonBg, VoidCrimsonSurface, VoidCrimsonElevated)
            VoidThemePreset.MIDNIGHT_BLUE -> Triple(VoidMidnightBg, VoidMidnightSurface, VoidMidnightElevated)
            else -> Triple(VoidAmoledBlack, VoidDeepCharcoal, VoidSurfaceCharcoal)
        }
        val secondaryAccent = when (themePreset) {
            VoidThemePreset.CRIMSON_NIGHT -> NeonPurple
            VoidThemePreset.MIDNIGHT_BLUE -> CyberCyan
            else -> PhonkCrimson
        }
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            primaryContainer = accentColor.copy(alpha = 0.20f),
            onPrimaryContainer = Color.White,
            secondary = secondaryAccent,
            onSecondary = Color.White,
            background = bg,
            onBackground = VoidTextPrimary,
            surface = surf,
            onSurface = VoidTextPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = VoidTextSecondary,
            outline = VoidOutlineDark,
            error = PhonkCrimson,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = isLight
                isAppearanceLightNavigationBars = isLight
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VoidTypography,
        content = content
    )
}
