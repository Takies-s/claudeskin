package com.claudeskin.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeOrange
import kotlin.math.cos
import kotlin.math.sin

private val LeafGreen = Color(0xFF788C5D)

/**
 * The empty state's line illustration: a citrus fruit held in an open hand, with
 * leaf, stem, sun ticks and sparkles. Anthropic draws this by hand for each
 * release, so this is a faithful-in-spirit vector — same thin ink strokes, same
 * terracotta fruit, same quiet composition above the greeting — rather than a
 * copy of their artwork.
 */
@Composable
fun ClaudeEmptyArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun at(x: Float, y: Float) = Offset(x * w, y * h)

        val ink = ClaudeDark
        val hairline = 1.3.dp.toPx()
        val thin = 1.0.dp.toPx()

        val fruitCenter = at(0.5f, 0.42f)
        val fruitRadius = w * 0.185f

        // Sun ticks fanning over the fruit, the way the reference's illustration
        // is ringed with short strokes.
        for (i in 0..8) {
            val angle = Math.PI * (1.05 + i * 0.1125)
            val start = Offset(
                fruitCenter.x + cos(angle).toFloat() * fruitRadius * 1.32f,
                fruitCenter.y + sin(angle).toFloat() * fruitRadius * 1.32f,
            )
            val end = Offset(
                fruitCenter.x + cos(angle).toFloat() * fruitRadius * 1.52f,
                fruitCenter.y + sin(angle).toFloat() * fruitRadius * 1.52f,
            )
            drawLine(
                color = ink.copy(alpha = 0.55f),
                start = start,
                end = end,
                strokeWidth = thin,
                cap = StrokeCap.Round,
            )
        }

        // Stem and two leaves.
        drawLine(
            color = ink,
            start = at(0.5f, 0.235f),
            end = at(0.5f, 0.265f),
            strokeWidth = hairline * 1.4f,
            cap = StrokeCap.Round,
        )
        val leftLeaf = Path().apply {
            moveTo(at(0.495f, 0.245f).x, at(0.495f, 0.245f).y)
            cubicTo(
                at(0.40f, 0.14f).x, at(0.40f, 0.14f).y,
                at(0.29f, 0.13f).x, at(0.29f, 0.13f).y,
                at(0.285f, 0.20f).x, at(0.285f, 0.20f).y,
            )
            cubicTo(
                at(0.33f, 0.255f).x, at(0.33f, 0.255f).y,
                at(0.43f, 0.26f).x, at(0.43f, 0.26f).y,
                at(0.495f, 0.245f).x, at(0.495f, 0.245f).y,
            )
            close()
        }
        val rightLeaf = Path().apply {
            moveTo(at(0.515f, 0.24f).x, at(0.515f, 0.24f).y)
            cubicTo(
                at(0.61f, 0.125f).x, at(0.61f, 0.125f).y,
                at(0.72f, 0.125f).x, at(0.72f, 0.125f).y,
                at(0.725f, 0.195f).x, at(0.725f, 0.195f).y,
            )
            cubicTo(
                at(0.68f, 0.25f).x, at(0.68f, 0.25f).y,
                at(0.58f, 0.255f).x, at(0.58f, 0.255f).y,
                at(0.515f, 0.24f).x, at(0.515f, 0.24f).y,
            )
            close()
        }
        listOf(leftLeaf, rightLeaf).forEach { leaf ->
            drawPath(leaf, color = LeafGreen.copy(alpha = 0.85f))
            drawPath(leaf, color = ink, style = Stroke(width = hairline))
        }
        drawLine(
            color = ink.copy(alpha = 0.8f),
            start = at(0.47f, 0.235f),
            end = at(0.33f, 0.175f),
            strokeWidth = thin,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ink.copy(alpha = 0.8f),
            start = at(0.53f, 0.235f),
            end = at(0.665f, 0.17f),
            strokeWidth = thin,
            cap = StrokeCap.Round,
        )

        // Fruit.
        drawCircle(color = ClaudeOrange.copy(alpha = 0.92f), radius = fruitRadius, center = fruitCenter)
        drawCircle(
            color = ink,
            radius = fruitRadius,
            center = fruitCenter,
            style = Stroke(width = hairline),
        )
        // Two quiet shading arcs, lower-left, like the reference's hatching.
        drawArc(
            color = ink.copy(alpha = 0.35f),
            startAngle = 55f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(fruitCenter.x - fruitRadius * 0.62f, fruitCenter.y - fruitRadius * 0.62f),
            size = Size(fruitRadius * 1.24f, fruitRadius * 1.24f),
            style = Stroke(width = thin, cap = StrokeCap.Round),
        )
        drawArc(
            color = ink.copy(alpha = 0.25f),
            startAngle = 60f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(fruitCenter.x - fruitRadius * 0.38f, fruitCenter.y - fruitRadius * 0.38f),
            size = Size(fruitRadius * 0.76f, fruitRadius * 0.76f),
            style = Stroke(width = thin, cap = StrokeCap.Round),
        )

        // Cupped hand under the fruit.
        val cup = Path().apply {
            moveTo(at(0.145f, 0.665f).x, at(0.145f, 0.665f).y)
            cubicTo(
                at(0.185f, 0.815f).x, at(0.185f, 0.815f).y,
                at(0.33f, 0.90f).x, at(0.33f, 0.90f).y,
                at(0.5f, 0.90f).x, at(0.5f, 0.90f).y,
            )
            cubicTo(
                at(0.67f, 0.90f).x, at(0.67f, 0.90f).y,
                at(0.815f, 0.815f).x, at(0.815f, 0.815f).y,
                at(0.855f, 0.665f).x, at(0.855f, 0.665f).y,
            )
        }
        drawPath(cup, color = ink, style = Stroke(width = hairline * 1.15f, cap = StrokeCap.Round))

        val thumb = Path().apply {
            moveTo(at(0.145f, 0.665f).x, at(0.145f, 0.665f).y)
            cubicTo(
                at(0.175f, 0.585f).x, at(0.175f, 0.585f).y,
                at(0.29f, 0.565f).x, at(0.29f, 0.565f).y,
                at(0.33f, 0.625f).x, at(0.33f, 0.625f).y,
            )
        }
        drawPath(thumb, color = ink, style = Stroke(width = hairline * 1.15f, cap = StrokeCap.Round))

        val fingers = Path().apply {
            moveTo(at(0.245f, 0.775f).x, at(0.245f, 0.775f).y)
            cubicTo(
                at(0.32f, 0.855f).x, at(0.32f, 0.855f).y,
                at(0.40f, 0.875f).x, at(0.40f, 0.875f).y,
                at(0.47f, 0.875f).x, at(0.47f, 0.875f).y,
            )
            moveTo(at(0.755f, 0.775f).x, at(0.755f, 0.775f).y)
            cubicTo(
                at(0.68f, 0.855f).x, at(0.68f, 0.855f).y,
                at(0.60f, 0.875f).x, at(0.60f, 0.875f).y,
                at(0.53f, 0.875f).x, at(0.53f, 0.875f).y,
            )
        }
        drawPath(fingers, color = ink.copy(alpha = 0.45f), style = Stroke(width = thin, cap = StrokeCap.Round))

        // Wrist hint.
        drawLine(
            color = ink.copy(alpha = 0.35f),
            start = at(0.33f, 0.90f),
            end = at(0.33f, 0.955f),
            strokeWidth = thin,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ink.copy(alpha = 0.35f),
            start = at(0.67f, 0.90f),
            end = at(0.67f, 0.955f),
            strokeWidth = thin,
            cap = StrokeCap.Round,
        )

        // Sparkles: tiny four-ray stars, scattered off-axis.
        fun sparkle(cx: Float, cy: Float, r: Float, alpha: Float) {
            val s = at(cx, cy)
            val len = w * r
            drawLine(ink.copy(alpha = alpha), Offset(s.x - len, s.y), Offset(s.x + len, s.y), thin, StrokeCap.Round)
            drawLine(ink.copy(alpha = alpha), Offset(s.x, s.y - len), Offset(s.x, s.y + len), thin, StrokeCap.Round)
        }
        sparkle(0.215f, 0.315f, 0.022f, 0.75f)
        sparkle(0.795f, 0.285f, 0.017f, 0.6f)
        sparkle(0.70f, 0.115f, 0.013f, 0.5f)
        sparkle(0.30f, 0.10f, 0.011f, 0.4f)
    }
}
