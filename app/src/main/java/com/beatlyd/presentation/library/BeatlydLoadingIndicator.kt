package com.beatlyd.presentation.library

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Soft eight-point Material You loading glyph (reference style 1). */
@Composable
fun BeatlydLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.dp,
) {
    val transition = rememberInfiniteTransition(label = "material-you-loading")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1350, easing = LinearEasing), RepeatMode.Restart),
        label = "material-you-loading-rotation",
    )
    Canvas(modifier.semantics { contentDescription = "Cargando" }) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = minOf(size.width, size.height) * .46f
        val inner = outer * .68f
        val points = Path().apply {
            for (i in 0 until 16) {
                val radius = if (i % 2 == 0) outer else inner
                val angle = -PI / 2 + i * PI / 8
                val p = Offset(cx + cos(angle).toFloat() * radius, cy + sin(angle).toFloat() * radius)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        rotate(rotation, Offset(cx, cy)) {
            drawPath(points, color, style = Stroke(width = strokeWidth.toPx(), pathEffect = PathEffect.cornerPathEffect(strokeWidth.toPx() * 1.5f)))
        }
    }
}
