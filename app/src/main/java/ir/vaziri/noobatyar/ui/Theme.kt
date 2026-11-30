package ir.vaziri.noobatyar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

@Composable
fun ShiftinoTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

@Composable
fun NoobatYarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    ShiftinoTheme(themeMode = if (darkTheme) "DARK" else "LIGHT", content = content)
}
