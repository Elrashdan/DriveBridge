package dev.drivebridge.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DriveColors = darkColorScheme(
    primary = Color(0xFFB5F247),
    onPrimary = Color(0xFF1A2605),
    secondary = Color(0xFF63D8D0),
    onSecondary = Color(0xFF00201E),
    background = Color(0xFF08111B),
    onBackground = Color(0xFFE7EDF5),
    surface = Color(0xFF101D2A),
    onSurface = Color(0xFFE7EDF5),
    surfaceVariant = Color(0xFF1B2A38),
    onSurfaceVariant = Color(0xFFB7C5D3),
    error = Color(0xFFFF6B6B)
)

@Composable
fun DriveBridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DriveColors, content = content)
}
