package se.kvrgic.mediawristremote.phone.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import se.kvrgic.mediawristremote.phone.media.SkipButtonMode

private const val PRIVACY_POLICY_URL = "https://github.com/zoomix/zyx-media-controller/blob/main/docs/privacy.md"

private enum class PhoneScreen(val menuTitle: String) {
    HOME("Now playing"),
    APP_CONTROLS("Per-app watch controls"),
    DIAGNOSTICS("Diagnostics"),
}

data class PhoneActions(
    val openSettings: () -> Unit,
    val refresh: () -> Unit,
    val installOnWatch: () -> Unit,
    val togglePlayback: () -> Unit,
    val skipPrevious: () -> Unit,
    val skipNext: () -> Unit,
    val selectSession: (String) -> Unit,
    val setSkipButtonMode: (String?, SkipButtonMode) -> Unit,
    val setHiddenOnWatch: (String, Boolean) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneApp(uiState: PhonePlayerUiState, actions: PhoneActions) {
    var currentScreen by rememberSaveable { mutableStateOf(PhoneScreen.HOME) }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    BackHandler(enabled = currentScreen != PhoneScreen.HOME) { currentScreen = PhoneScreen.HOME }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Media Wrist Remote", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = uiState.appLabel.ifBlank { "Phone companion" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Open menu")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        for (screen in PhoneScreen.entries) {
                            DropdownMenuItem(
                                text = { Text(screen.menuTitle) },
                                onClick = {
                                    menuExpanded = false
                                    currentScreen = screen
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Refresh") },
                            onClick = {
                                menuExpanded = false
                                actions.refresh()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Install on watch") },
                            onClick = {
                                menuExpanded = false
                                actions.installOnWatch()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Privacy policy") },
                            onClick = {
                                menuExpanded = false
                                uriHandler.openUri(PRIVACY_POLICY_URL)
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (currentScreen) {
            PhoneScreen.HOME -> SessionListScreen(uiState = uiState, actions = actions, modifier = modifier)
            PhoneScreen.APP_CONTROLS -> AppControlsScreen(
                uiState = uiState,
                onSetSkipButtonMode = actions.setSkipButtonMode,
                onSetHiddenOnWatch = actions.setHiddenOnWatch,
                modifier = modifier,
            )
            PhoneScreen.DIAGNOSTICS -> DiagnosticsScreen(uiState = uiState, modifier = modifier)
        }
    }
}
