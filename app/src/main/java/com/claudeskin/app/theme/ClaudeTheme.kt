package com.claudeskin.app.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val ClaudeCream = Color(0xFFFAF9F5)
val ClaudeOrange = Color(0xFFD97757)
val ClaudeDark = Color(0xFF262624)
val ClaudeMuted = Color(0xFF6F6B62)
val ClaudeBubbleUser = Color(0xFFF0EEE6)
val ClaudeSurfaceVariant = Color(0xFFF1EFE9)
val ClaudeOutline = Color(0xFFE4E1D8)
val ClaudePrimaryContainer = Color(0xFFF7E3DA)

val ClaudeColorScheme: ColorScheme = lightColorScheme(
    primary = ClaudeOrange,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF7E3DA),
    onPrimaryContainer = ClaudeDark,
    secondary = ClaudeOrange,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7E3DA),
    onSecondaryContainer = ClaudeDark,
    background = ClaudeCream,
    onBackground = ClaudeDark,
    surface = ClaudeCream,
    onSurface = ClaudeDark,
    surfaceVariant = ClaudeSurfaceVariant,
    onSurfaceVariant = ClaudeMuted,
    surfaceTint = ClaudeOrange,
    surfaceBright = Color(0xFFFDFCF9),
    surfaceDim = Color(0xFFE9E6DD),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = Color(0xFFF7F5EF),
    surfaceContainerHigh = Color(0xFFF2F0E9),
    surfaceContainerHighest = Color(0xFFECE9E1),
    inverseSurface = ClaudeDark,
    inverseOnSurface = ClaudeCream,
    outline = ClaudeOutline,
    outlineVariant = Color(0xEBE7E0D2),
    scrim = Color(0x33000000),
)

val ClaudeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

val ClaudeTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ClaudeSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
        color = ClaudeDark,
    ),
    headlineMedium = TextStyle(
        fontFamily = ClaudeSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        color = ClaudeDark,
    ),
    titleLarge = TextStyle(
        fontFamily = ClaudeSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = ClaudeDark,
    ),
    titleMedium = TextStyle(
        fontFamily = ClaudeSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = ClaudeDark,
    ),
    bodyLarge = TextStyle(
        fontFamily = ClaudeSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        color = ClaudeDark,
    ),
    bodyMedium = TextStyle(
        fontFamily = ClaudeSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = ClaudeDark,
    ),
    labelLarge = TextStyle(
        fontFamily = ClaudeSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        color = ClaudeDark,
    ),
    labelSmall = TextStyle(
        fontFamily = ClaudeSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        color = ClaudeDark,
    ),
)

@Composable
fun ClaudeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClaudeColorScheme,
        typography = ClaudeTypography,
        shapes = ClaudeShapes,
        content = content,
    )
}

/**
 * The face used for Claude's replies. The real app lets you pick between its
 * serif and sans faces in Settings, so the choice is threaded through here.
 */
val LocalAssistantFont = staticCompositionLocalOf<FontFamily> { ClaudeSerif }

/** Assistant prose style: Claude renders assistant replies in a serif face. */
@Composable
fun assistantTextStyle(): TextStyle = TextStyle(
    fontFamily = LocalAssistantFont.current,
    fontWeight = FontWeight.Normal,
    fontSize = 17.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.05.sp,
    color = ClaudeDark,
)
