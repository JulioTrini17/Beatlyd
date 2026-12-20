package com.beatlyd.presentation.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
internal fun PlayerStyleFinish(style: PlayerThemeStyle, palette: AlbumPalette, content: @Composable () -> Unit) {
    val detailed = style in setOf(
        PlayerThemeStyle.RETRO_CASSETTE_HUD, PlayerThemeStyle.MINIMAL_ZEN,
        PlayerThemeStyle.GLASSMORPHISM_FROST, PlayerThemeStyle.VINYL_TURNTABLE,
        PlayerThemeStyle.AURORA_GLOW, PlayerThemeStyle.WARM_WAVY,
    )
    if (!detailed) {
        content()
        return
    }
    Box(Modifier.fillMaxSize().drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val unit = density
        val accent = palette.vibrantAccent
        when (style) {
            PlayerThemeStyle.RETRO_CASSETTE_HUD -> {
                for (i in 0..19) {
                    val x = w * (i + 1) / 21f
                    val length = if (i % 5 == 0) 7f else 3f
                    drawLine(accent.copy(alpha = .38f), Offset(x, h - 3f * unit),
                        Offset(x, h - (3f + length) * unit), unit)
                }
            }
            PlayerThemeStyle.VINYL_TURNTABLE -> {
                for (i in 1..5) {
                    val r = i * 8f * unit
                    drawCircle(accent.copy(alpha = .15f), r, Offset(w, h), style = Stroke(unit))
                }
            }
            PlayerThemeStyle.MINIMAL_ZEN -> {
                drawLine(accent.copy(alpha = .32f), Offset(w * .40f, h - 4f * unit),
                    Offset(w * .60f, h - 4f * unit), unit)
            }
            PlayerThemeStyle.GLASSMORPHISM_FROST -> {
                drawLine(palette.onSurfaceContent.copy(alpha = .20f), Offset(w * .12f, h - 4f * unit),
                    Offset(w * .88f, h - 4f * unit), unit)
            }
            PlayerThemeStyle.AURORA_GLOW, PlayerThemeStyle.WARM_WAVY -> {
                val wave = Path().apply {
                    moveTo(0f, h - 4f * unit)
                    cubicTo(w * .25f, h - 16f * unit, w * .55f, h + 6f * unit, w, h - 5f * unit)
                }
                drawPath(wave, Brush.horizontalGradient(listOf(accent.copy(alpha = .12f),
                    palette.warmSurface.copy(alpha = .45f), accent.copy(alpha = .32f))), style = Stroke(2f * unit))
            }
            else -> Unit
        }
    }) { content() }
}
