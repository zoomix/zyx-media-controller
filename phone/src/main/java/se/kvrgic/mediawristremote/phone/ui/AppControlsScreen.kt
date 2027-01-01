package se.kvrgic.mediawristremote.phone.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import se.kvrgic.mediawristremote.phone.media.PlayedApp
import se.kvrgic.mediawristremote.phone.media.SkipButtonMode

@Composable
fun AppControlsScreen(
    uiState: PhonePlayerUiState,
    onSetSkipButtonMode: (String?, SkipButtonMode) -> Unit,
    onSetHiddenOnWatch: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PerAppControlsCard(
            playedApps = uiState.playedApps,
            currentPackageName = uiState.appPackageName,
            onSetSkipButtonMode = onSetSkipButtonMode,
            onSetHiddenOnWatch = onSetHiddenOnWatch,
        )
    }
}

@Composable
private fun PerAppControlsCard(
    playedApps: List<PlayedApp>,
    currentPackageName: String,
    onSetSkipButtonMode: (String?, SkipButtonMode) -> Unit,
    onSetHiddenOnWatch: (String, Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Per-app watch controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Choose what the watch Prev and Next buttons do for each media app, or hide an app from the watch entirely. Routing stays on the phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (playedApps.isEmpty()) {
                Text("Apps will appear here after they play media.")
            } else {
                playedApps.forEach { app ->
                    AppControlRow(app, app.packageName == currentPackageName, onSetSkipButtonMode, onSetHiddenOnWatch)
                }
            }
        }
    }
}

@Composable
fun AppSettings(
    app: PlayedApp,
    onSetSkipButtonMode: (String?, SkipButtonMode) -> Unit,
    onSetHiddenOnWatch: (String, Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show on watch", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = !app.hiddenOnWatch,
                onCheckedChange = { show -> onSetHiddenOnWatch(app.packageName, !show) },
            )
        }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SkipButtonMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = app.skipButtonMode == mode,
                    onClick = { onSetSkipButtonMode(app.packageName, mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, SkipButtonMode.entries.size),
                ) {
                    Text(mode.shortTitle)
                }
            }
        }
    }
}

@Composable
private fun AppControlRow(
    app: PlayedApp,
    isCurrent: Boolean,
    onSetSkipButtonMode: (String?, SkipButtonMode) -> Unit,
    onSetHiddenOnWatch: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        resolvedAppDisplayName(context, app),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isCurrent) Text("Now", style = MaterialTheme.typography.labelLarge)
            }
            AppSettings(app, onSetSkipButtonMode, onSetHiddenOnWatch)
        }
    }
}

private fun resolvedAppDisplayName(context: Context, app: PlayedApp): String {
    val fromPm = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(app.packageName, 0)).toString().trim()
    }.getOrNull()
    if (!fromPm.isNullOrBlank() && fromPm != app.packageName) return fromPm
    val persisted = app.displayName.trim()
    if (persisted.isNotEmpty() && persisted != app.packageName) return persisted
    if (!fromPm.isNullOrBlank()) return fromPm
    return persisted.ifBlank { app.packageName }
}

private val SkipButtonMode.shortTitle: String
    get() = when (this) {
        SkipButtonMode.SEEK -> "Seek"
        SkipButtonMode.TRACK -> "Tracks"
    }
