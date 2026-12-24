package com.zerocore.linux.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val ZcBg = Color(0xFF0B0D17)
val ZcSurface = Color(0xFF121626)
val ZcSurfaceVariant = Color(0xFF1A1F35)
val ZcAccent = Color(0xFF8B5CF6)
val ZcAccentLight = Color(0xFFC4B5FD)
val ZcCyan = Color(0xFF22D3EE)
val ZcGreen = Color(0xFF34D399)
val ZcAmber = Color(0xFFFBBF24)
val ZcRed = Color(0xFFF87171)
val ZcText = Color(0xFFF1F5F9)
val ZcTextMuted = Color(0xFF94A3B8)

private val ZeroCoreDarkScheme = darkColorScheme(
    primary = ZcAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2A214A),
    onPrimaryContainer = ZcAccentLight,
    secondary = ZcCyan,
    onSecondary = Color(0xFF06252C),
    secondaryContainer = Color(0xFF102A36),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = ZcGreen,
    background = ZcBg,
    onBackground = ZcText,
    surface = ZcSurface,
    onSurface = ZcText,
    surfaceVariant = ZcSurfaceVariant,
    onSurfaceVariant = ZcTextMuted,
    outline = Color(0xFF2E3554),
    outlineVariant = Color(0xFF20253D),
    error = ZcRed
)

@Composable
fun ZeroCoreTheme(
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current)
    } else {
        ZeroCoreDarkScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
