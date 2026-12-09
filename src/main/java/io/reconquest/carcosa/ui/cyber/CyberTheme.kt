package io.reconquest.carcosa.ui.cyber

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val vaultColors = darkColorScheme(
    primary = Color(0xFFFFBD4A),
    onPrimary = Color(0xFF281900),
    secondary = Color(0xFFE3CAA0),
    surface = Color(0xFF121517),
    surfaceContainerHigh = Color(0xFF25292C),
    onSurface = Color(0xFFF1F2F2),
    onSurfaceVariant = Color(0xFFBFC5C9),
    outline = Color(0xFF889196),
)

@Composable
fun CyberTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = vaultColors, content = content)
}
