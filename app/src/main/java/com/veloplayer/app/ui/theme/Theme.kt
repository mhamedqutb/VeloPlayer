package com.veloplayer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF090D16)
val ObsidianSurface = Color(0xFF111726)
val ObsidianCard = Color(0xFF161E31)
val ObsidianElevated = Color(0xFF1E2942)
val ElectricCyan = Color(0xFF00E5FF)
val VividViolet = Color(0xFF7C4DFF)
val LiveCrimson = Color(0xFFFF3D71)
val EmeraldOk = Color(0xFF00E676)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val SubtleBorder = Color(0xFF24304A)

private val VeloDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF04131A),
    primaryContainer = Color(0xFF0D3042),
    onPrimaryContainer = ElectricCyan,
    secondary = VividViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF261A4D),
    onSecondaryContainer = Color(0xFFD6C8FF),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = SubtleBorder,
    error = LiveCrimson
)

private val VeloTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp)
)

@Composable
fun VeloPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VeloDarkScheme,
        typography = VeloTypography,
        content = content
    )
}
