package com.mmx.agent.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens lifted from MiniMax Code (light theme). */
object Mmx {
    val Ink = Color(0xFF0B0B0C)
    val InkSoft = Color(0xFF6E6E73)
    val InkFaint = Color(0xFFA0A0A6)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFF4F4F6)
    val SurfaceSunk = Color(0xFFEFEFF2)
    val Line = Color(0xFFECECF0)
    val Accent = Color(0xFF2F6BFF)
    val AccentSoft = Color(0xFFEDF3FF)
    val Glow = Color(0xFFDCE8FF)

    val InputRadius = 28.dp
    val CardRadius = 16.dp
    val PillRadius = 22.dp
}

private val MmxColors = lightColorScheme(
    primary = Mmx.Ink,
    onPrimary = Color.White,
    secondary = Mmx.Accent,
    background = Mmx.Surface,
    onBackground = Mmx.Ink,
    surface = Mmx.Surface,
    onSurface = Mmx.Ink,
    surfaceVariant = Mmx.SurfaceMuted,
    onSurfaceVariant = Mmx.InkSoft,
    outline = Mmx.Line
)

private val MmxTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        color = Mmx.Ink,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Medium,
        color = Mmx.Ink
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = Mmx.Ink
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 26.sp,
        color = Mmx.Ink
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 24.sp,
        color = Mmx.Ink
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = Mmx.Ink
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = Mmx.InkSoft
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = Mmx.InkFaint
    )
)

private val MmxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MmxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MmxColors,
        typography = MmxTypography,
        shapes = MmxShapes,
        content = content
    )
}
