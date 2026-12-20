package com.beatlyd.presentation.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val label: String) { SYSTEM("Sistema"), LIGHT("Claro"), DARK("Oscuro") }

enum class AppPalette(val label: String, val seed: Color, val secondary: Color, val tertiary: Color) {
    HUE("Tonos", Color(0xFF5267D5), Color(0xFF59618C), Color(0xFF79536B)),
    VIBRANT("Vibrante", Color(0xFF6750A4), Color(0xFF006B5B), Color(0xFF9B4058)),
    CONTENT("Contenido", Color(0xFF006B5F), Color(0xFF476000), Color(0xFF8A4C00)),
    RAINBOW("Arcoíris", Color(0xFF6750A4), Color(0xFF006B7A), Color(0xFF9A4055)),
    FRUIT_SALAD("Ensalada de frutas", Color(0xFF386A20), Color(0xFF006B5B), Color(0xFF8A4C00)),
    MONO("Monocromo", Color(0xFF5D5D66), Color(0xFF5A626B), Color(0xFF6A5B69)),
    CUSTOM("Personalizada", Color(0xFF6750A4), Color(0xFF006B5B), Color(0xFF9B4058)),
}

data class BeatlydThemeSettings(
    val mode: AppThemeMode = AppThemeMode.SYSTEM,
    val useSystemColors: Boolean = true,
    val extraDark: Boolean = false,
    val palette: AppPalette = AppPalette.HUE,
    val customSeed: Color = Color(0xFF6750A4),
)

class BeatlydThemeStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("beatlyd_theme", Context.MODE_PRIVATE)
    private val mutableSettings = MutableStateFlow(readSettings())
    val settings: StateFlow<BeatlydThemeSettings> = mutableSettings.asStateFlow()

    fun setMode(value: AppThemeMode) = update { it.copy(mode = value) }
    fun setUseSystemColors(value: Boolean) = update { it.copy(useSystemColors = value) }
    fun setExtraDark(value: Boolean) = update { it.copy(extraDark = value) }
    fun setPalette(value: AppPalette) = update { it.copy(palette = value, useSystemColors = false) }
    fun setCustomSeed(value: Color) = update { it.copy(customSeed = value, palette = AppPalette.CUSTOM, useSystemColors = false) }

    private fun update(transform: (BeatlydThemeSettings) -> BeatlydThemeSettings) {
        val next = transform(mutableSettings.value)
        preferences.edit()
            .putString("mode", next.mode.name)
            .putBoolean("system_colors", next.useSystemColors)
            .putBoolean("extra_dark", next.extraDark)
            .putString("palette", next.palette.name)
            .putInt("custom_seed", next.customSeed.toArgb())
            .apply()
        mutableSettings.value = next
    }

    private fun readSettings(): BeatlydThemeSettings {
        val mode = runCatching { AppThemeMode.valueOf(preferences.getString("mode", null).orEmpty()) }.getOrDefault(AppThemeMode.SYSTEM)
        val palette = runCatching { AppPalette.valueOf(preferences.getString("palette", null).orEmpty()) }.getOrDefault(AppPalette.HUE)
        return BeatlydThemeSettings(
            mode = mode,
            useSystemColors = preferences.getBoolean("system_colors", true),
            extraDark = preferences.getBoolean("extra_dark", false),
            palette = palette,
            customSeed = Color(preferences.getInt("custom_seed", AppPalette.CUSTOM.seed.toArgb())),
        )
    }
}

val LocalBeatlydThemeStore = staticCompositionLocalOf<BeatlydThemeStore> {
    error("BeatlydThemeStore debe proporcionarse desde BeatlydTheme")
}

@Composable
fun BeatlydTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { BeatlydThemeStore(context) }
    val settings by store.settings.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.mode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val palette = AppPalette.entries.firstOrNull { it == settings.palette } ?: AppPalette.HUE
    val seed = if (palette == AppPalette.CUSTOM) settings.customSeed else palette.seed
    val baseScheme = when {
        settings.useSystemColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
        settings.useSystemColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = seed.lift(.34f), secondary = palette.secondary.lift(.42f), tertiary = palette.tertiary.lift(.42f))
        else -> lightColorScheme(primary = seed, secondary = palette.secondary, tertiary = palette.tertiary)
    }
    val colors = if (dark && settings.extraDark) baseScheme.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF050505),
        surfaceVariant = Color(0xFF111216),
        surfaceTint = seed,
    ) else baseScheme
    val animatedColors = colors.copy(
        primary = animateColorAsState(colors.primary, tween(460), label = "themePrimaryMorph").value,
        onPrimary = animateColorAsState(colors.onPrimary, tween(460), label = "themeOnPrimaryMorph").value,
        primaryContainer = animateColorAsState(colors.primaryContainer, tween(460), label = "themePrimaryContainerMorph").value,
        onPrimaryContainer = animateColorAsState(colors.onPrimaryContainer, tween(460), label = "themeOnPrimaryContainerMorph").value,
        secondary = animateColorAsState(colors.secondary, tween(460), label = "themeSecondaryMorph").value,
        secondaryContainer = animateColorAsState(colors.secondaryContainer, tween(460), label = "themeSecondaryContainerMorph").value,
        tertiary = animateColorAsState(colors.tertiary, tween(460), label = "themeTertiaryMorph").value,
        tertiaryContainer = animateColorAsState(colors.tertiaryContainer, tween(460), label = "themeTertiaryContainerMorph").value,
        background = animateColorAsState(colors.background, tween(460), label = "themeBackgroundMorph").value,
        surface = animateColorAsState(colors.surface, tween(460), label = "themeSurfaceMorph").value,
        surfaceVariant = animateColorAsState(colors.surfaceVariant, tween(460), label = "themeSurfaceVariantMorph").value,
    )
    CompositionLocalProvider(LocalBeatlydThemeStore provides store) {
        MaterialTheme(colorScheme = animatedColors, content = content)
    }
}

private fun Color.lift(amount: Float): Color = Color(
    red = red + (1f - red) * amount,
    green = green + (1f - green) * amount,
    blue = blue + (1f - blue) * amount,
    alpha = alpha,
)
