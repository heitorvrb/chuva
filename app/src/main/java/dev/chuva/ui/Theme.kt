package dev.chuva.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

val Background = Color(0xFF121212)
val Surface = Color(0xFF1E1E1E)
val Blue = Color(0xFF2EA3F2)

@Composable
fun ChuvaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue,
            background = Background,
            surface = Background,
            surfaceContainer = Surface,
            surfaceContainerHigh = Surface,
            onPrimary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFFBBBBBB),
        ),
    ) {
        // Sem Surface por trás, a cor padrão de ícones e textos seria preta: fica branca.
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}
