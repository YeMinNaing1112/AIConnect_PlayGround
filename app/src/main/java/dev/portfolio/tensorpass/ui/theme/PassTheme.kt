package dev.portfolio.tensorpass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Night = darkColorScheme(
    primary = Color(0xFF76E4C1),
    onPrimary = Color(0xFF00382D),
    background = Color(0xFF0C1017),
    surface = Color(0xFF0C1017),
    surfaceContainer = Color(0xFF161D28),
    secondaryContainer = Color(0xFF173D38),
    onSecondaryContainer = Color(0xFF92F5D5),
    onSurfaceVariant = Color(0xFFABB8CA)
)

@Composable
fun PassTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Night, content = content)
}
