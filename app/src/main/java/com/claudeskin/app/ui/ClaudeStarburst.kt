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
            drawLine(
                color = color,
                start = Offset(center.x + dx * inner, center.y + dy * inner),
                end = Offset(center.x + dx * outer, center.y + dy * outer),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}
