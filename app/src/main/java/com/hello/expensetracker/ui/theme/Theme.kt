package com.hello.expensetracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppTheme {
    BLUE, GREEN, PURPLE
}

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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
