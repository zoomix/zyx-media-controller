package se.kvrgic.mediawristremote.wear.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.VerticalPagerScaffold
import kotlinx.coroutines.flow.drop
import se.kvrgic.mediawristremote.wear.data.MediaConnectionStatus
import se.kvrgic.mediawristremote.wear.data.PlayerUiState

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    onRefresh: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSelectSessionAt: (Int) -> Unit,
) {
    AppScaffold {
        when {
            !uiState.isPhoneReachable -> StatusScreen(
                title = "Phone disconnected",
                body = "Keep the phone nearby and open the companion app once.",
                actionLabel = "Retry",
                onAction = onRefresh,
            )

            !uiState.hasLoadedState -> StatusScreen(
                title = "Connecting",
                body = "Waiting for the phone.",
                actionLabel = "Refresh",
                onAction = onRefresh,
            )

            uiState.connectionStatus == MediaConnectionStatus.PERMISSION_REQUIRED -> StatusScreen(
                title = "Permission needed",
                body = "Enable Notification Access in the phone app.",
                actionLabel = "Refresh",
                onAction = onRefresh,
            )

            uiState.connectionStatus == MediaConnectionStatus.NO_SESSION -> StatusScreen(
                title = "Nothing playing",
                body = "Start media on the phone.",
                actionLabel = "Refresh",
                onAction = onRefresh,
            )

            else -> ActivePlayerScreen(
                uiState = uiState,
                onTogglePlayback = onTogglePlayback,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onSelectSessionAt = onSelectSessionAt,
            )
        }
    }
}

@Composable
private fun StatusScreen(title: String, body: String, actionLabel: String, onAction: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState, edgeButton = { EdgeButton(onClick = onAction) { Text(actionLabel) } }) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            item { Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
            item { Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
        }
    }
}

/** One page per media session; the artwork pages behind a fixed set of controls. */
@Composable
private fun ActivePlayerScreen(
    uiState: PlayerUiState,
    onTogglePlayback: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSelectSessionAt: (Int) -> Unit,
) {
    val pageCount = uiState.sessionCount.coerceAtLeast(1)
    val phonePage = uiState.sessionIndex.coerceIn(1, pageCount) - 1
    val pagerState = rememberPagerState(initialPage = phonePage, pageCount = { pageCount })
    val currentPhonePage by rememberUpdatedState(phonePage)

    // Phone -> watch sync: if the phone switches session, align the pager.
    LaunchedEffect(phonePage, pageCount) {
        if (!pagerState.isScrollInProgress && pagerState.currentPage != phonePage) {
            pagerState.animateScrollToPage(phonePage)
        }
    }

    // Watch -> phone sync: commit once a swipe settles on another session.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .drop(1)
            .collect { page ->
                if (page != currentPhonePage) onSelectSessionAt(page + 1)
            }
    }

    val page = pagerState.currentPage.coerceIn(0, pageCount - 1)
    val tile = uiState.sessionCarousel.getOrNull(page)
    val title = tile?.title?.takeIf { it.isNotBlank() } ?: uiState.title.ifBlank { "Unknown track" }
    val subtitle = (tile?.let { it.artist.ifBlank { it.appName } } ?: "").ifBlank { uiState.artist.ifBlank { uiState.appName } }

    VerticalPagerScaffold(pagerState = pagerState) {
        Box(modifier = Modifier.fillMaxSize()) {
            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
                val token = uiState.sessionCarousel.getOrNull(index)?.artworkToken?.takeIf { it.isNotBlank() }
                    ?: if (index == phonePage) uiState.artworkToken else ""
                Artwork(uiState, token)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Title is anchored above the controls, so extra lines grow upward.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 28.dp, bottom = 6.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }

                TransportControls(uiState.isPlaying, onTogglePlayback, onSkipPrevious, onSkipNext)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 10.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun Artwork(uiState: PlayerUiState, token: String) {
    val bitmap = uiState.artwork[token]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, Color.Black))),
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Artwork", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            // Scrim keeps the text readable on bright covers.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
            )
        }
    }
}

@Composable
private fun TransportControls(isPlaying: Boolean, onTogglePlayback: () -> Unit, onSkipPrevious: () -> Unit, onSkipNext: () -> Unit) {
    val sideColors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.Black.copy(alpha = 0.55f), contentColor = Color.White)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = onSkipPrevious, colors = sideColors) {
            ControlIcon(Icons.Rounded.FastRewind, "Previous")
        }
        FilledIconButton(onClick = onTogglePlayback, modifier = Modifier.size(IconButtonDefaults.LargeButtonSize)) {
            ControlIcon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) "Pause" else "Play")
        }
        FilledTonalIconButton(onClick = onSkipNext, colors = sideColors) {
            ControlIcon(Icons.Rounded.FastForward, "Next")
        }
    }
}

@Composable
private fun ControlIcon(vector: ImageVector, description: String) {
    Icon(imageVector = vector, contentDescription = description, modifier = Modifier.size(28.dp))
}
