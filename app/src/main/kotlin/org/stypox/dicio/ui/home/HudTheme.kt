package org.stypox.dicio.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Colors of the Jarvis HUD: cyan on black, with red and gold accents in the style of the
 * Iron Man armor.
 */
object Hud {
    val Bg = Color(0xFF02070D)
    val Cyan = Color(0xFF19D3FF)
    val Cyan2 = Color(0xFF7AF0FF)
    val Ink = Color(0xFFBFEFFF)
    val Dim = Color(0xFF5FA3B8)
    val Gold = Color(0xFFFFB000)
    val Gold2 = Color(0xFFFFD873)
    val Red = Color(0xFFFF3B3B)
    val Red2 = Color(0xFFFF9A8A)

    val Mono = FontFamily.Monospace

    fun title(size: TextUnit, color: Color = Cyan) = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        letterSpacing = 0.24.em(size),
        color = color,
    )

    fun mono(size: TextUnit, color: Color = Dim) = TextStyle(
        fontFamily = Mono,
        fontSize = size,
        letterSpacing = 0.06.em(size),
        color = color,
    )

    // letter spacing proportional to the font size, like "em" in CSS
    private fun Double.em(size: TextUnit) = (size.value * this).sp
}

/**
 * Dark Material color scheme in the HUD colors, so that the cards produced by skills and by the
 * wake word setup blend in with the rest of the HUD.
 */
private val hudColorScheme = darkColorScheme(
    primary = Hud.Cyan,
    onPrimary = Hud.Bg,
    primaryContainer = Color(0xFF0B3A4A),
    onPrimaryContainer = Hud.Ink,
    secondary = Hud.Gold,
    onSecondary = Hud.Bg,
    secondaryContainer = Color(0xFF0A2632),
    onSecondaryContainer = Hud.Ink,
    tertiary = Hud.Red2,
    onTertiary = Hud.Bg,
    tertiaryContainer = Color(0xFF3A1010),
    onTertiaryContainer = Hud.Red2,
    background = Hud.Bg,
    onBackground = Hud.Ink,
    surface = Color(0xFF06121C),
    onSurface = Hud.Ink,
    surfaceVariant = Color(0xFF0A1C28),
    onSurfaceVariant = Hud.Dim,
    surfaceContainer = Color(0xFF071722),
    surfaceContainerHigh = Color(0xFF0A1C28),
    surfaceContainerHighest = Color(0xFF0D2230),
    surfaceContainerLow = Color(0xFF05101A),
    outline = Color(0xFF1C6C80),
    outlineVariant = Color(0xFF123E4C),
    error = Hud.Red,
    onError = Hud.Bg,
    errorContainer = Color(0xFF3A1010),
    onErrorContainer = Hud.Red2,
)

@Composable
fun HudTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = hudColorScheme, content = content)
}
