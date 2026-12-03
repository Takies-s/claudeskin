@file:OptIn(ExperimentalTextApi::class)

package com.claudeskin.app.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.claudeskin.app.R

/**
 * Claude sets prose in a sturdy optical-size serif and its interface in a wide,
 * low-contrast grotesque. Anthropic's Copernicus and Styrene are not
 * redistributable, so this ships the closest open faces and drives them with the
 * same optical-size axes:
 *
 * - Source Serif 4 for assistant prose and greetings (Copernicus stand-in).
 * - Inter for chrome, controls and labels (Styrene stand-in).
 *
 * Both are variable fonts, so weights come from the weight axis rather than
 * being synthesized, and optical sizing keeps small text from looking thin at
 * 12-14sp while headings stay tighter.
 */
private fun serifFont(weight: Int, opsz: Float, italic: Boolean = false): Font =
    Font(
        resId = if (italic) R.font.source_serif_italic else R.font.source_serif,
        weight = FontWeight(weight),
        style = if (italic) FontStyle.Italic else FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.opticalSizing(opsz.sp),
        ),
    )

private fun sansFont(weight: Int, opsz: Float): Font =
    Font(
        resId = R.font.inter,
        weight = FontWeight(weight),
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.opticalSizing(opsz.sp),
        ),
    )

val ClaudeSerif: FontFamily = FontFamily(
    serifFont(400, 16f),
    serifFont(500, 18f),
    serifFont(600, 32f),
    serifFont(400, 16f, italic = true),
    serifFont(500, 18f, italic = true),
)

val ClaudeMono: FontFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
)

val ClaudeSans: FontFamily = FontFamily(
    sansFont(400, 14f),
    sansFont(500, 14f),
    sansFont(600, 20f),
    sansFont(700, 20f),
)
