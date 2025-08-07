package minealex.fileconverter.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF3F51B5), // Indigo
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC5CAE9),
    onPrimaryContainer = Color(0xFF000C60),
    secondary = Color(0xFF9C27B0), // Purple
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1BEE7),
    onSecondaryContainer = Color(0xFF38006b),
    tertiary = Color(0xFF009688), // Teal
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB2DFDB),
    onTertiaryContainer = Color(0xFF003737),
    error = Color(0xFFB00020),
    onError = Color.White,
    background = Color(0xFFF5F5F5), // Light Gray
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF444746),
    outline = Color(0xFF79747E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9FA8DA), // Light Indigo
    onPrimary = Color(0xFF1A237E),
    primaryContainer = Color(0xFF303F9F),
    onPrimaryContainer = Color(0xFFE8EAF6),
    secondary = Color(0xFFCE93D8), // Light Purple
    onSecondary = Color(0xFF4A148C),
    secondaryContainer = Color(0xFF7B1FA2),
    onSecondaryContainer = Color(0xFFF3E5F5),
    tertiary = Color(0xFF80CBC4), // Light Teal
    onTertiary = Color(0xFF004D40),
    tertiaryContainer = Color(0xFF00796B),
    onTertiaryContainer = Color(0xFFE0F2F1),
    error = Color(0xFFCF6679),
    onError = Color(0xFF111111),
    background = Color(0xFF121212),
    onBackground = Color(0xFFEAE1D9),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFEAE1D9),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99)
)

@Composable
fun FileConverterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaterialTheme.typography, // Using default M3 typography for now
        shapes = MaterialTheme.shapes, // Using default M3 shapes for now
        content = content
    )
}
