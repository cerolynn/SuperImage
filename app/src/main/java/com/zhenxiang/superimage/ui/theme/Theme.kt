package com.zhenxiang.superimage.ui.theme

import android.app.Activity
import android.graphics.Color
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = cerolynn_light_accent,
    onPrimary = white,
    primaryContainer = cerolynn_light_surface_variant,
    onPrimaryContainer = black,
    secondary = cerolynn_light_accent,
    onSecondary = white,
    secondaryContainer = cerolynn_light_surface_variant,
    onSecondaryContainer = black,
    tertiary = cerolynn_light_accent,
    onTertiary = white,
    tertiaryContainer = cerolynn_light_surface_variant,
    onTertiaryContainer = black,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    outline = cerolynn_light_outline,
    background = cerolynn_light_bg,
    onBackground = black,
    surface = cerolynn_light_surface,
    onSurface = black,
    surfaceVariant = cerolynn_light_surface_variant,
    onSurfaceVariant = black,
    inverseSurface = cerolynn_dark_surface,
    inverseOnSurface = white,
    inversePrimary = md_theme_light_inversePrimary,
    surfaceTint = cerolynn_light_surface,
    outlineVariant = md_theme_light_outlineVariant,
    scrim = md_theme_light_scrim,
)

private val DarkColors = darkColorScheme(
    primary = cerolynn_accent_blue,
    onPrimary = cerolynn_on_accent,
    primaryContainer = cerolynn_dark_surface_variant,
    onPrimaryContainer = cerolynn_text_primary,
    secondary = cerolynn_accent_blue,
    onSecondary = cerolynn_on_accent,
    secondaryContainer = cerolynn_dark_surface_variant,
    onSecondaryContainer = cerolynn_text_primary,
    tertiary = cerolynn_accent_blue,
    onTertiary = cerolynn_on_accent,
    tertiaryContainer = cerolynn_dark_surface_variant,
    onTertiaryContainer = cerolynn_text_primary,
    error = md_theme_dark_error,
    onError = md_theme_dark_onError,
    errorContainer = md_theme_dark_errorContainer,
    onErrorContainer = md_theme_dark_onErrorContainer,
    outline = cerolynn_dark_outline,
    background = cerolynn_dark_bg,
    onBackground = cerolynn_text_primary,
    surface = cerolynn_dark_surface,
    onSurface = cerolynn_text_primary,
    surfaceVariant = cerolynn_dark_surface_variant,
    onSurfaceVariant = cerolynn_text_secondary,
    inverseSurface = cerolynn_text_primary,
    inverseOnSurface = cerolynn_dark_bg,
    inversePrimary = md_theme_dark_inversePrimary,
    surfaceTint = cerolynn_dark_surface,
    outlineVariant = md_theme_dark_outlineVariant,
    scrim = md_theme_dark_scrim,
)

@Composable
fun MonoTheme(
    lightMode: Boolean = !isSystemInDarkTheme(),
    customAccent: androidx.compose.ui.graphics.Color? = null,
    content: @Composable () -> Unit
) {
    val base = if (lightMode) LightColors else DarkColors
    val colors = if (customAccent != null) {
        val onAccent = if (customAccent.luminance() > 0.45f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
        base.copy(primary = customAccent, onPrimary = onAccent, secondary = customAccent, onSecondary = onAccent, tertiary = customAccent, onTertiary = onAccent)
    } else base

    val view = LocalView.current
    val activity = view.context as? Activity
    activity?.let {
        val window = it.window
        if (!view.isInEditMode) {
            SideEffect {
                window.statusBarColor = Color.TRANSPARENT
                window.navigationBarColor = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && lightMode) Color.BLACK else Color.TRANSPARENT
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightMode
                    isAppearanceLightNavigationBars = lightMode
                }
            }
        }
    }

    MaterialTheme(colorScheme = colors, shapes = Shapes, content = content, typography = Typography)
}
