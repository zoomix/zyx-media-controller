package se.kvrgic.mediawristremote.phone.ui

import android.graphics.Bitmap
import se.kvrgic.mediawristremote.phone.media.CommandDiagnostics
import se.kvrgic.mediawristremote.phone.media.PlayedApp
import se.kvrgic.mediawristremote.phone.media.SkipButtonMode

data class CustomActionDiagnostic(val label: String, val action: String, val extras: String)

data class SessionUi(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val stateLabel: String,
    val isPlaying: Boolean,
    val hiddenOnWatch: Boolean,
    val duration: Long,
    val position: Long,
    val skipButtonMode: SkipButtonMode,
    val artwork: Bitmap?,
    val appIcon: Bitmap?,
)

data class PhonePlayerUiState(
    val notificationAccessEnabled: Boolean = false,
    val sessions: List<SessionUi> = emptyList(),
    val selectedSessionId: String = "",
    val appLabel: String = "",
    val appPackageName: String = "",
    val availableActions: Long = 0L,
    val standardActionDiagnostics: List<String> = emptyList(),
    val customActionDiagnostics: List<CustomActionDiagnostic> = emptyList(),
    val notificationActionDiagnostics: List<String> = emptyList(),
    val playedApps: List<PlayedApp> = emptyList(),
    val lastCommandRoute: String = CommandDiagnostics.lastRoute,
    val artworkToken: String = "",
)
