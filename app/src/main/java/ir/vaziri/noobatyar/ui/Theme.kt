package ir.vaziri.noobatyar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF1E6B52),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4EFE4),
    onPrimaryContainer = Color(0xFF0D382B),
    secondary = Color(0xFF9E5C25),
    secondaryContainer = Color(0xFFFBE4CE),
    onSecondaryContainer = Color(0xFF4A280B),
    background = Color(0xFFF7F9F7),
    surface = Color.White,
    onSurface = Color(0xFF191C1B),
    onSurfaceVariant = Color(0xFF404944),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF66D0A7),
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF1F4D3C),
    onPrimaryContainer = Color(0xFFB8F3DA),
    secondary = Color(0xFFE2B083),
    secondaryContainer = Color(0xFF382B1F),
    onSecondaryContainer = Color(0xFFFFDCC4),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    surfaceVariant = Color(0xFF2C2C2C),
    onSurface = Color(0xFFE3E3E3),
    onSurfaceVariant = Color(0xFFC4C4C4),
    error = Color(0xFFF2B8B5)
)

private val OceanLightColors = lightColorScheme(
    primary = Color(0xFF006A8E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC5E9FF),
    onPrimaryContainer = Color(0xFF001F2B),
    secondary = Color(0xFF35685E),
    tertiary = Color(0xFF825500)
)

private val OceanDarkColors = darkColorScheme(
    primary = Color(0xFF83D5FF),
    secondary = Color(0xFF9FE1D1),
    tertiary = Color(0xFFFFC783)
)

private val VioletLightColors = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF7D5260),
    tertiary = Color(0xFF495D92)
)

private val VioletDarkColors = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    secondary = Color(0xFFE7BBDD),
    tertiary = Color(0xFFB8C7FF)
)

private val CoralLightColors = lightColorScheme(
    primary = Color(0xFFB3261E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD4),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF795900),
    tertiary = Color(0xFF386A3C)
)

private val CoralDarkColors = darkColorScheme(
    primary = Color(0xFFFFB4A8),
    secondary = Color(0xFFFFD8A8),
    tertiary = Color(0xFFB8DDBD)
)

private val AppTypography = Typography().let { defaults ->
    val font = FontFamily.SansSerif
    Typography(
        displayLarge = defaults.displayLarge.copy(fontFamily = font),
        displayMedium = defaults.displayMedium.copy(fontFamily = font),
        displaySmall = defaults.displaySmall.copy(fontFamily = font),
        headlineLarge = defaults.headlineLarge.copy(fontFamily = font),
        headlineMedium = defaults.headlineMedium.copy(fontFamily = font),
        headlineSmall = defaults.headlineSmall.copy(fontFamily = font),
        titleLarge = defaults.titleLarge.copy(fontFamily = font),
        titleMedium = defaults.titleMedium.copy(fontFamily = font),
        titleSmall = defaults.titleSmall.copy(fontFamily = font),
        bodyLarge = defaults.bodyLarge.copy(fontFamily = font, lineHeight = defaults.bodyLarge.lineHeight * 1.12f),
        bodyMedium = defaults.bodyMedium.copy(fontFamily = font, lineHeight = defaults.bodyMedium.lineHeight * 1.12f),
        bodySmall = defaults.bodySmall.copy(fontFamily = font, lineHeight = defaults.bodySmall.lineHeight * 1.15f),
        labelLarge = defaults.labelLarge.copy(fontFamily = font),
        labelMedium = defaults.labelMedium.copy(fontFamily = font),
        labelSmall = defaults.labelSmall.copy(fontFamily = font)
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ShiftinoTheme(
    themeMode: String = "SYSTEM",
    themeColor: String = "EMERALD",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colors = when (themeColor) {
        "OCEAN" -> if (darkTheme) OceanDarkColors else OceanLightColors
        "VIOLET" -> if (darkTheme) VioletDarkColors else VioletLightColors
        "CORAL" -> if (darkTheme) CoralDarkColors else CoralLightColors
        "SYSTEM" -> if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (darkTheme) DarkColors else LightColors
        else -> if (darkTheme) DarkColors else LightColors
    }

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

@Composable
fun NoobatYarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    ShiftinoTheme(themeMode = if (darkTheme) "DARK" else "LIGHT", content = content)
}
