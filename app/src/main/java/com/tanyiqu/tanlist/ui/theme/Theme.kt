package com.tanyiqu.tanlist.ui.theme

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

val Primary = Color(0xFF4C7DF0)
val PrimaryPressed = Color(0xFF3B69D6)
val PrimarySoft = Color(0xFFEAF1FF)
val Background = Color(0xFFF4F6FB)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceMuted = Color(0xFFF8FAFD)
val BorderColor = Color(0xFFE6EBF3)
val TextPrimary = Color(0xFF1F2430)
val TextSecondary = Color(0xFF6B7280)
val TextTertiary = Color(0xFF9AA3B2)
val DangerColor = Color(0xFFE5484D)
val WarningColor = Color(0xFFD9822B)
val SuccessColor = Color(0xFF2F9E6B)
val PriorityLow = Color(0xFF3B82F6)
val PriorityMedium = Color(0xFFD99A1B)
val PriorityHigh = Color(0xFFE5484D)

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = PrimarySoft,
    onPrimaryContainer = Color(0xFF1B3A8C),
    secondary = Color(0xFF7C6CF2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0EDFF),
    onSecondaryContainer = Color(0xFF3A2E8C),
    tertiary = Color(0xFF4C9AFF),
    background = Background,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderColor,
    outlineVariant = Color(0xFFEDF1F7),
    error = DangerColor,
    onError = Color.White,
    errorContainer = Color(0xFFFFF1F1),
    onErrorContainer = Color(0xFF9B1C1F),
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = TextPrimary, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = TextPrimary, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = TextSecondary, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = TextSecondary),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun TanListTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
