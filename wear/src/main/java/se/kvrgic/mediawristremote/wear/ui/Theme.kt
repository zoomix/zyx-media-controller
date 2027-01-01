package se.kvrgic.mediawristremote.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.dynamicColorScheme

/** Follows the watch face colors on Wear OS 6+, and the stock Material 3 scheme before that. */
@Composable
fun MediaWristRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = dynamicColorScheme(LocalContext.current) ?: ColorScheme(), content = content)
}
