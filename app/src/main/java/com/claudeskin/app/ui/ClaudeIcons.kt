package com.claudeskin.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand-drawn stand-ins for Claude's line icons. Material's filled glyphs are
 * chunkier than the app's 1.7-unit strokes, which is why the chrome used to read
 * as "an Android app with the right colours" instead of Claude. Every icon is a
 * 24-unit viewport stroked in the current tint.
 */
object ClaudeIcons {

    val Hamburger: ImageVector = strokeIcon("Hamburger") {
        line(4f, 7f, 20f, 7f)
        line(4f, 12f, 20f, 12f)
        line(4f, 17f, 20f, 17f)
    }

    val Compose: ImageVector = strokeIcon("Compose") {
        // rounded square with a pencil cutting into its top-right corner
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(13f, 4.5f)
            horizontalLineTo(7f)
            curveTo(5.6f, 4.5f, 4.5f, 5.6f, 4.5f, 7f)
            verticalLineTo(17f)
            curveTo(4.5f, 18.4f, 5.6f, 19.5f, 7f, 19.5f)
            horizontalLineTo(17f)
            curveTo(18.4f, 19.5f, 19.5f, 18.4f, 19.5f, 17f)
            verticalLineTo(11f)
        }
        line(11f, 13f, 20f, 4f)
        line(15.5f, 3.5f, 20.5f, 8.5f)
    }

    val Mic: ImageVector = strokeIcon("Mic") {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 3.5f)
            curveTo(10.6f, 3.5f, 9.5f, 4.6f, 9.5f, 6f)
            verticalLineTo(11f)
            curveTo(9.5f, 12.4f, 10.6f, 13.5f, 12f, 13.5f)
            curveTo(13.4f, 13.5f, 14.5f, 12.4f, 14.5f, 11f)
            verticalLineTo(6f)
            curveTo(14.5f, 4.6f, 13.4f, 3.5f, 12f, 3.5f)
            close()
            moveTo(6.5f, 11f)
            curveTo(6.5f, 14f, 9f, 16.5f, 12f, 16.5f)
            curveTo(15f, 16.5f, 17.5f, 14f, 17.5f, 11f)
            moveTo(12f, 16.5f)
            verticalLineTo(20f)
        }
    }

    val ArrowUp: ImageVector = strokeIcon("ArrowUp", width = 2f) {
        line(12f, 19f, 12f, 5.5f)
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5.5f, 11.5f)
            lineTo(12f, 5f)
            lineTo(18.5f, 11.5f)
        }
    }

    val Plus: ImageVector = strokeIcon("Plus", width = 1.8f) {
        line(12f, 5f, 12f, 19f)
        line(5f, 12f, 19f, 12f)
    }

    val Search: ImageVector = strokeIcon("Search", width = 1.7f) {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(11f, 4.5f)
            curveTo(7.4f, 4.5f, 4.5f, 7.4f, 4.5f, 11f)
            curveTo(4.5f, 14.6f, 7.4f, 17.5f, 11f, 17.5f)
            curveTo(14.6f, 17.5f, 17.5f, 14.6f, 17.5f, 11f)
            curveTo(17.5f, 7.4f, 14.6f, 4.5f, 11f, 4.5f)
            close()
            moveTo(15.6f, 15.6f)
            lineTo(20f, 20f)
        }
    }
}

private fun strokeIcon(
    name: String,
    width: Float = 1.7f,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply(block).build()

private fun ImageVector.Builder.line(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    width: Float = 1.7f,
) {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
    ) {
        moveTo(x1, y1)
        lineTo(x2, y2)
    }
}
