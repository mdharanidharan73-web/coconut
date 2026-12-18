package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = ForestTintSoft,
    onPrimaryContainer = ForestGreen,
    secondary = CoconutGreen,
    onSecondary = Color.White,
    secondaryContainer = CoconutCream,
    onSecondaryContainer = PrimaryText,
    tertiary = AccentTeal,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = PrimaryText,
    surface = CardWhite,
    onSurface = PrimaryText,
    surfaceVariant = CoconutCream,
    onSurfaceVariant = SecondaryText,
    outline = BorderSubtle,
    error = UnpaidRedText,
    onError = Color.White,
    errorContainer = UnpaidRedBg,
    onErrorContainer = UnpaidRedText
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentTeal,
    onPrimary = Color(0xFF062019),
    primaryContainer = Color(0xFF153D2C),
    onPrimaryContainer = Color(0xFFD6EFE2),
    secondary = CoconutGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF28241E),
    onSecondaryContainer = CoconutCream,
    tertiary = AccentTeal,
    onTertiary = Color(0xFF062019),
    background = Color(0xFF0F1613),
    onBackground = Color(0xFFF0F4F1),
    surface = Color(0xFF17211C),
    onSurface = Color(0xFFF0F4F1),
    surfaceVariant = Color(0xFF212D27),
    onSurfaceVariant = Color(0xFFA7B3AC),
    outline = Color(0xFF2D3B34),
    error = Color(0xFFF4A8A8),
    onError = Color(0xFF5E1B1B)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MadeshTheme(
    themeMode: String = "Light",
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "Dark" -> true
        "System" -> isSystemInDarkTheme()
        else -> false
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
