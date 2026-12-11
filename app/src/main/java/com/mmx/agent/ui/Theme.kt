package com.mmx.agent.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens lifted from MiniMax Code; two palettes for light / dark. */
data class MmxPalette(
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceSunk: Color,
    val card: Color,
    val page: Color,
    val line: Color,
    val accent: Color,
    val accentSoft: Color,
    val glow: Color,
    val danger: Color,
    val ok: Color,
)

private val LightPalette = MmxPalette(
    ink = Color(0xFF0B0B0C),
    inkSoft = Color(0xFF6E6E73),
    inkFaint = Color(0xFFA0A0A6),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF4F4F6),
    surfaceSunk = Color(0xFFEDEDF0),
    card = Color(0xFFFFFFFF),
    page = Color(0xFFF2F2F3),
    line = Color(0xFFECECF0),
    accent = Color(0xFF2F6BFF),
    accentSoft = Color(0xFFEDF3FF),
    glow = Color(0xFFDCE8FF),
    danger = Color(0xFFC0392B),
    ok = Color(0xFF30A46C),
)

private val DarkPalette = MmxPalette(
    ink = Color(0xFFF3F3F5),
    inkSoft = Color(0xFFA2A2AA),
    inkFaint = Color(0xFF6E6E76),
    surface = Color(0xFF0E0E10),
    surfaceMuted = Color(0xFF1C1C1F),
    surfaceSunk = Color(0xFF26262B),
    card = Color(0xFF17171A),
    page = Color(0xFF0A0A0B),
    line = Color(0xFF2A2A2F),
    accent = Color(0xFF6E9BFF),
    accentSoft = Color(0xFF18233D),
    glow = Color(0xFF14203A),
    danger = Color(0xFFFF6B5E),
    ok = Color(0xFF4CC38A),
)

val LocalMmxPalette = staticCompositionLocalOf { LightPalette }

object Mmx {
    val Ink: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.ink
    val InkSoft: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.inkSoft
    val InkFaint: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.inkFaint
    val Surface: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.surface
    val SurfaceMuted: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.surfaceMuted
    val SurfaceSunk: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.surfaceSunk
    val Card: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.card
    val Page: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.page
    val Line: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.line
    val Accent: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.accent
    val AccentSoft: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.accentSoft
    val Glow: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.glow
    val Danger: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.danger
    val Ok: Color
        @Composable @ReadOnlyComposable get() = LocalMmxPalette.current.ok

    val InputRadius = 28.dp
    val CardRadius = 20.dp
    val GroupRadius = 16.dp
    val PillRadius = 22.dp
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B0B0C),
    onPrimary = Color.White,
    secondary = Color(0xFF2F6BFF),
    background = Color(0xFFF2F2F3),
    onBackground = Color(0xFF0B0B0C),
    surface = Color.White,
    onSurface = Color(0xFF0B0B0C),
    surfaceVariant = Color(0xFFF4F4F6),
    onSurfaceVariant = Color(0xFF6E6E73),
    outline = Color(0xFFECECF0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF3F3F5),
    onPrimary = Color(0xFF0E0E10),
    secondary = Color(0xFF6E9BFF),
    background = Color(0xFF0A0A0B),
    onBackground = Color(0xFFF3F3F5),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFF3F3F5),
    surfaceVariant = Color(0xFF1C1C1F),
    onSurfaceVariant = Color(0xFFA2A2AA),
    outline = Color(0xFF2A2A2F)
)

private val MmxTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 29.sp, fontWeight = FontWeight.Normal),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp)
)

private val MmxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MmxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalMmxPalette provides if (darkTheme) DarkPalette else LightPalette
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = MmxTypography,
            shapes = MmxShapes,
            content = content
        )
    }
}
