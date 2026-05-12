package com.hello.expensetracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.hello.expensetracker.ui.components.GlassColorSet

enum class AppTheme {
    BLUE, GREEN, PURPLE
}

// Glass color sets - tuned for visible glass-on-gradient effect
private val LightGlassColors = GlassColorSet(
    glassStart = Color.White.copy(alpha = 0.45f),
    glassEnd = Color.White.copy(alpha = 0.15f),
    borderHighlight = Color.White.copy(alpha = 0.75f),
    borderShadow = Color.White.copy(alpha = 0.20f),
    shadow = Color.Black.copy(alpha = 0.08f)
)

private val DarkGlassColors = GlassColorSet(
    glassStart = Color.White.copy(alpha = 0.12f),
    glassEnd = Color.White.copy(alpha = 0.05f),
    borderHighlight = Color.White.copy(alpha = 0.30f),
    borderShadow = Color.White.copy(alpha = 0.08f),
    shadow = Color.Black.copy(alpha = 0.30f)
)

val LocalGlassColors = staticCompositionLocalOf { LightGlassColors }

private val BlueLightColors = lightColorScheme(
    primary = BluePrimary,
    secondary = BlueSecondary,
    tertiary = BlueTertiary,
    background = Color(0xFFF8F9FA),
    surface = Color.White
)

private val BlueDarkColors = darkColorScheme(
    primary = BlueSecondary,
    secondary = BluePrimary,
    tertiary = Color(0xFF1E1E1E),
    background = DarkBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface
)

private val GreenLightColors = lightColorScheme(
    primary = GreenPrimary,
    secondary = GreenSecondary,
    tertiary = GreenTertiary,
    background = Color(0xFFF8F9FA),
    surface = Color.White
)

private val GreenDarkColors = darkColorScheme(
    primary = GreenSecondary,
    secondary = GreenPrimary,
    tertiary = Color(0xFF1B2E1C),
    background = DarkBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface
)

private val PurpleLightColors = lightColorScheme(
    primary = PurplePrimary,
    secondary = PurpleSecondary,
    tertiary = PurpleTertiary,
    background = Color(0xFFF8F9FA),
    surface = Color.White
)

private val PurpleDarkColors = darkColorScheme(
    primary = PurpleSecondary,
    secondary = PurplePrimary,
    tertiary = Color(0xFF2D1B4E),
    background = DarkBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface
)

@Composable
fun MyApplicationTheme(
    theme: AppTheme = AppTheme.BLUE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (theme) {
        AppTheme.BLUE -> if (darkTheme) BlueDarkColors else BlueLightColors
        AppTheme.GREEN -> if (darkTheme) GreenDarkColors else GreenLightColors
        AppTheme.PURPLE -> if (darkTheme) PurpleDarkColors else PurpleLightColors
    }

    val glassColors = if (darkTheme) DarkGlassColors else LightGlassColors

    CompositionLocalProvider(LocalGlassColors provides glassColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
