package com.eavisionlabs.vckodpaneli.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object VC {
    val Navy = Color(0xFF0A0F24)
    val NavyDeep = Color(0xFF060917)
    val Surface = Color(0xFF121A38)
    val Surface2 = Color(0xFF1A2450)
    val Stroke = Color(0xFF2A3670)
    val Cyan = Color(0xFF22F1E3)
    val CyanDim = Color(0xFF0E5F66)
    val Pink = Color(0xFFFF3EA5)
    val PinkDim = Color(0xFF5E1A47)
    val Text = Color(0xFFE8ECFF)
    val Muted = Color(0xFF8C97C7)
    val Amber = Color(0xFFFFC24B)
    val Red = Color(0xFFFF5A6E)
    val Green = Color(0xFF4BFFA5)
}

val Mono = FontFamily.Monospace

private val colors = darkColorScheme(
    primary = VC.Cyan,
    onPrimary = VC.NavyDeep,
    secondary = VC.Pink,
    onSecondary = VC.NavyDeep,
    background = VC.Navy,
    onBackground = VC.Text,
    surface = VC.Surface,
    onSurface = VC.Text,
    surfaceVariant = VC.Surface2,
    onSurfaceVariant = VC.Muted,
    outline = VC.Stroke,
    error = VC.Red,
)

private val typography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = 0.5.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.6.sp),
)

@Composable
fun VCTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
