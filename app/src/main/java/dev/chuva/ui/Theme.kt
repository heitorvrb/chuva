package dev.chuva.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.chuva.chart.ChartColors

/** Cores do Chuva. Seguem o modo claro/escuro do sistema. */
@Immutable
data class ChuvaColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val error: Color,
    val accent: Color,
    val dotInactive: Color,
    val chart: ChartColors,
)

private val Dark = ChuvaColors(
    background = Color(0xFF121212),
    card = Color(0xFF1E1E1E),
    text = Color.White,
    textSecondary = Color(0xFFBBBBBB),
    textTertiary = Color(0xFF888888),
    divider = Color(0xFF2A2A2A),
    error = Color(0xFFFF8A80),
    accent = Color(0xFF2EA3F2),
    dotInactive = Color(0xFF555555),
    chart = ChartColors.DARK,
)

private val Light = ChuvaColors(
    background = Color(0xFFFFFFFF),
    card = Color(0xFFF1F3F5),
    text = Color(0xFF111111),
    textSecondary = Color(0xFF555555),
    textTertiary = Color(0xFF777777),
    divider = Color(0xFFE3E3E3),
    error = Color(0xFFC62828),
    accent = Color(0xFF1976D2),
    dotInactive = Color(0xFFC4C4C4),
    chart = ChartColors.LIGHT,
)

private val LocalChuvaColors = staticCompositionLocalOf { Dark }

val chuvaColors: ChuvaColors
    @Composable get() = LocalChuvaColors.current

@Composable
fun ChuvaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) Dark else Light
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = Color.Black,
            secondaryContainer = Color(0xFF1F3A52), onSecondaryContainer = Color.White,
            background = c.background, surface = c.background,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.card,
            onBackground = c.text, onSurface = c.text, onSurfaceVariant = c.textSecondary,
            outline = Color(0xFF6E6E6E),
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = Color.White,
            secondaryContainer = Color(0xFFD6EBFA), onSecondaryContainer = Color(0xFF0B3A5E),
            background = c.background, surface = c.background,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.card,
            onBackground = c.text, onSurface = c.text, onSurfaceVariant = c.textSecondary,
            outline = Color(0xFFB0B0B0),
        )
    }
    MaterialTheme(colorScheme = scheme) {
        // Sem Surface por trás, a cor padrão de ícones e textos viria do LocalContentColor (preto).
        CompositionLocalProvider(LocalChuvaColors provides c, LocalContentColor provides c.text, content = content)
    }
}
