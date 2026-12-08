package com.ultracode.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ultra Code design tokens. */
object Ultra {
    val bg = Color(0xFF070A12)
    val bgDeep = Color(0xFF04060C)
    val card = Color(0xFF0F1626)
    val card2 = Color(0xFF151E33)
    val line = Color(0xFF1F2942)
    val text = Color(0xFFE9EFFA)
    val dim = Color(0xFF8C99B5)
    val violet = Color(0xFF7C5CFF)
    val violetSoft = Color(0xFF9B82FF)
    val cyan = Color(0xFF22D3EE)
    val green = Color(0xFF34D399)
    val amber = Color(0xFFFBBF24)
    val red = Color(0xFFFF6B81)

    val gradient: Brush = Brush.linearGradient(listOf(violet, cyan))
    val gradientSoft: Brush = Brush.linearGradient(
        listOf(violet.copy(alpha = 0.22f), cyan.copy(alpha = 0.12f))
    )
    val cardGradient: Brush = Brush.verticalGradient(listOf(card, card2))
}

private val UltraColors = darkColorScheme(
    primary = Ultra.violet,
    onPrimary = Color.White,
    primaryContainer = Ultra.violet.copy(alpha = 0.18f),
    onPrimaryContainer = Ultra.text,
    secondary = Ultra.cyan,
    onSecondary = Color(0xFF04121A),
    tertiary = Ultra.green,
    background = Ultra.bg,
    onBackground = Ultra.text,
    surface = Ultra.card,
    onSurface = Ultra.text,
    surfaceVariant = Ultra.card2,
    onSurfaceVariant = Ultra.dim,
    outline = Ultra.line,
    error = Ultra.red,
    onError = Color(0xFF1A0509)
)

private val UltraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        letterSpacing = 0.6.sp
    )
)

private val UltraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun UltraCodeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UltraColors,
        typography = UltraTypography,
        shapes = UltraShapes,
        content = content
    )
}
