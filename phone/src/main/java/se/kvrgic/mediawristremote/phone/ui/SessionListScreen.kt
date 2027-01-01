package se.kvrgic.mediawristremote.phone.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.kvrgic.mediawristremote.phone.media.PlayedApp
import se.kvrgic.mediawristremote.phone.media.SkipButtonMode

private val COLLAPSED_HEIGHT = 104.dp
private val EXPANDED_HEIGHT = COLLAPSED_HEIGHT * 2

@Composable
fun SessionListScreen(uiState: PhonePlayerUiState, actions: PhoneActions, modifier: Modifier = Modifier) {
    var settingsPackage by rememberSaveable { mutableStateOf<String?>(null) }
    val settingsApp = uiState.playedApps.firstOrNull { it.packageName == settingsPackage }
    if (settingsApp != null) {
        AppSettingsSheet(
            app = settingsApp,
            appLabel = uiState.sessions.firstOrNull { it.packageName == settingsPackage }?.appLabel.orEmpty().ifBlank { settingsApp.displayName },
            actions = actions,
            onDismiss = { settingsPackage = null },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!uiState.notificationAccessEnabled) {
            item(key = "permission") { PermissionCard(actions.openSettings) }
        } else if (uiState.sessions.isEmpty()) {
            item(key = "empty") { EmptyCard() }
        }
        items(uiState.sessions, key = { it.id }) { session ->
            SessionCard(
                session = session,
                isSelected = session.id == uiState.selectedSessionId,
                actions = actions,
                onOpenSettings = { settingsPackage = session.packageName },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun SessionCard(session: SessionUi, isSelected: Boolean, actions: PhoneActions, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val height by animateDpAsState(
        targetValue = if (isSelected) EXPANDED_HEIGHT else COLLAPSED_HEIGHT,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "sessionCardHeight",
    )
    Card(
        onClick = { actions.selectSession(session.id) },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { selected = isSelected },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Crossfade(targetState = isSelected, label = "sessionCardContent") { expanded ->
            if (expanded) ExpandedContent(session, actions, onOpenSettings) else CollapsedContent(session, onOpenSettings)
        }
    }
}

@Composable
private fun CollapsedContent(session: SessionUi, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(COLLAPSED_HEIGHT)
            .padding(start = 16.dp, top = 16.dp, end = 4.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Thumbnail(session)
        Column(modifier = Modifier.weight(1f)) {
            Text(session.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = session.subtitle(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (session.isPlaying) Icon(Icons.Rounded.GraphicEq, contentDescription = "Playing", tint = MaterialTheme.colorScheme.primary)
        SettingsButton(session, MaterialTheme.colorScheme.onSurfaceVariant, onOpenSettings)
    }
}

@Composable
private fun Thumbnail(session: SessionUi) {
    val image = session.artwork ?: session.appIcon
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = if (session.artwork != null) Modifier.fillMaxSize() else Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun ExpandedContent(session: SessionUi, actions: PhoneActions, onOpenSettings: () -> Unit) {
    val onImage = session.artwork != null
    val textColor = if (onImage) Color.White else MaterialTheme.colorScheme.onSurface
    Box(modifier = Modifier.fillMaxSize()) {
        if (session.artwork != null) {
            Image(
                bitmap = session.artwork.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.3f), Color.Black.copy(alpha = 0.78f)))),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
        ) {
            Text(session.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 40.dp))
            Text(session.subtitle(), style = MaterialTheme.typography.bodyMedium, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (session.duration > 0L) {
                Text("${formatTime(session.position)} / ${formatTime(session.duration)}", style = MaterialTheme.typography.labelMedium, color = textColor)
            }
            Spacer(modifier = Modifier.weight(1f))
            TransportControls(session, actions)
        }
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            SettingsButton(session, textColor, onOpenSettings)
        }
    }
}

@Composable
private fun SettingsButton(session: SessionUi, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Rounded.Tune, contentDescription = "Watch settings for ${session.appLabel.ifBlank { "this app" }}", tint = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSettingsSheet(app: PlayedApp, appLabel: String, actions: PhoneActions, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(appLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            AppSettings(app, actions.setSkipButtonMode, actions.setHiddenOnWatch)
        }
    }
}

@Composable
private fun TransportControls(session: SessionUi, actions: PhoneActions) {
    val seeks = session.skipButtonMode == SkipButtonMode.SEEK
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = actions.skipPrevious, modifier = Modifier.size(52.dp)) {
            Icon(if (seeks) Icons.Rounded.FastRewind else Icons.Rounded.SkipPrevious, contentDescription = if (seeks) "Rewind" else "Previous")
        }
        FilledIconButton(onClick = actions.togglePlayback, modifier = Modifier.size(64.dp)) {
            Icon(
                imageVector = if (session.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (session.isPlaying) "Pause" else "Play",
                modifier = Modifier.size(34.dp),
            )
        }
        FilledTonalIconButton(onClick = actions.skipNext, modifier = Modifier.size(52.dp)) {
            Icon(if (seeks) Icons.Rounded.FastForward else Icons.Rounded.SkipNext, contentDescription = if (seeks) "Forward" else "Next")
        }
    }
}

@Composable
private fun PermissionCard(onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Notification access needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("To see what is playing, Media Wrist Remote needs Notification Access. It reads titles, artists, cover art, app names and the buttons in playback notifications, also in the background, and sends what is playing to your paired watch. Nothing is sent to the developer.")
            Button(onClick = onOpenSettings) { Text("Open Notification Access") }
        }
    }
}

@Composable
private fun EmptyCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nothing playing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Start playback in an app on your phone.")
        }
    }
}

private fun SessionUi.subtitle(): String = listOf(if (hiddenOnWatch) "Hidden on watch" else "", artist, appLabel, stateLabel).filter { it.isNotBlank() }.joinToString(" · ")

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1000L
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}
