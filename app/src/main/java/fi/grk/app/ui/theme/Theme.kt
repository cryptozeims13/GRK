package fi.grk.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GrkBackground = Color(0xFF071018)
val GrkSurface = Color(0xFF0E1A24)
val GrkSurfaceHigh = Color(0xFF152433)
val GrkTeal = Color(0xFF4FD2C8)
val GrkGold = Color(0xFFE0B15A)
val GrkInk = Color(0xFFE7F1F4)
val GrkMuted = Color(0xFF9BB0BA)
val GrkDanger = Color(0xFFFF8A80)

private val GrkDarkColors = darkColorScheme(
    primary = GrkTeal,
    onPrimary = Color(0xFF04201E),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFD4FFFB),
    secondary = GrkGold,
    onSecondary = Color(0xFF2A1E05),
    secondaryContainer = Color(0xFF4A3814),
    onSecondaryContainer = Color(0xFFFFE7B8),
    background = GrkBackground,
    onBackground = GrkInk,
    surface = GrkSurface,
    onSurface = GrkInk,
    surfaceVariant = GrkSurfaceHigh,
    onSurfaceVariant = GrkMuted,
    error = GrkDanger,
    onError = Color(0xFF3B0907),
    outline = Color(0xFF3A5160),
)

@Composable
fun GrkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrkDarkColors,
        content = content,
    )
}
