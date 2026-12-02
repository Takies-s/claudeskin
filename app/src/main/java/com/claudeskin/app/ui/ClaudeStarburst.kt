package com.claudeskin.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.claudeskin.app.theme.ClaudeOrange
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Claude starburst mark, drawn as rounded rays. Used in the empty state and
 * as the app's visual signature.
 */
@Composable
fun ClaudeStarburst(
    modifier: Modifier = Modifier,
    color: Color = ClaudeOrange,
    rays: Int = 16,
    innerRatio: Float = 0.16f,
    strokeRatio: Float = 0.11f,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outer = size.minDimension / 2f
        val inner = outer * innerRatio
        val stroke = outer * strokeRatio
        repeat(rays) { i ->
            val angle = (Math.PI * 2.0 * i / rays).toFloat()
            val dx = cos(angle)
            val dy = sin(angle)
            val length = RayLengths[i % RayLengths.size]
            val width = RayWidths[i % RayWidths.size]
            drawLine(
                color = color,
                start = Offset(center.x + dx * inner, center.y + dy * inner),
                end = Offset(center.x + dx * outer * length, center.y + dy * outer * length),
                strokeWidth = stroke * width,
                cap = StrokeCap.Round,
            )
        }
    }
}

private val RayLengths = floatArrayOf(
    0.92f, 0.74f, 0.86f, 0.70f,
    1.00f, 0.80f, 0.72f, 0.90f,
    0.96f, 0.74f, 0.84f, 0.72f,
    0.98f, 0.80f, 0.70f, 0.88f,
)

private val RayWidths = floatArrayOf(
    1.00f, 0.82f, 0.95f, 0.78f,
    1.05f, 0.88f, 0.76f, 0.96f,
    1.00f, 0.82f, 0.92f, 0.78f,
    1.02f, 0.86f, 0.74f, 0.94f,
)
