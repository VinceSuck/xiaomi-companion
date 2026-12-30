package io.github.vincesuck.xiaomicompanion.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OneUiDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0B1D34),
    primaryContainer = Color(0xFF1F3A5F),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFF81C995),
    onSecondary = Color(0xFF0B2A17),
    tertiary = Color(0xFFFDD663),
    onTertiary = Color(0xFF2E2300),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF1A1D21),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF262A2F),
    onSurfaceVariant = Color(0xFFB0B6BD),
    outline = Color(0xFF444A52),
    error = Color(0xFFF28B82),
    onError = Color(0xFF3B0907)
)

@Composable
fun XiaomiCompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OneUiDarkColors,
        content = content
    )
}
