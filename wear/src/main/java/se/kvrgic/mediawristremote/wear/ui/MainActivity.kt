package se.kvrgic.mediawristremote.wear.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import se.kvrgic.mediawristremote.wear.data.MediaControlViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MediaControlViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            MediaWristRemoteTheme {
                val uiState by viewModel.uiState.collectAsState()
                PlayerScreen(
                    uiState = uiState,
                    onRefresh = viewModel::refreshConnection,
                    onTogglePlayback = viewModel::togglePlayback,
                    onSkipPrevious = viewModel::skipPrevious,
                    onSkipNext = viewModel::skipNext,
                    onSelectSessionAt = viewModel::selectSessionAt,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.startListening()
    }

    override fun onStop() {
        viewModel.stopListening()
        super.onStop()
    }
}
