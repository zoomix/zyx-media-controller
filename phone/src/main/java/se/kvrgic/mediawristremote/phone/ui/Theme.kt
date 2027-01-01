package se.kvrgic.mediawristremote.phone.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun MediaWristRemoteTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFF9AD7FF),
            secondary = Color(0xFFB9C8DA),
            tertiary = Color(0xFFFFC4DD),
            surface = Color(0xFF101418),
            background = Color(0xFF0B0F12),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF006493),
            secondary = Color(0xFF50606F),
            tertiary = Color(0xFF8A4565),
            surface = Color(0xFFF7FAFD),
            background = Color(0xFFF3F7FB),
        )
    }
    MaterialTheme(colorScheme = colors) {
        Surface(color = MaterialTheme.colorScheme.background, content = content)
    }
}
