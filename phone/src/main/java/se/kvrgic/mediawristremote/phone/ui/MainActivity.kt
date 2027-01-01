package se.kvrgic.mediawristremote.phone.ui

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.drawable.toBitmap
import se.kvrgic.mediawristremote.phone.media.CommandDiagnostics
import se.kvrgic.mediawristremote.phone.media.MediaCommandDispatcher
import se.kvrgic.mediawristremote.phone.media.MediaControllerRegistry
import se.kvrgic.mediawristremote.phone.media.NotificationAccess
import se.kvrgic.mediawristremote.phone.media.NotificationActionRegistry
import se.kvrgic.mediawristremote.phone.media.PhoneControlPreferences
import se.kvrgic.mediawristremote.phone.media.SkipButtonMode
import se.kvrgic.mediawristremote.phone.media.artworkBitmap
import se.kvrgic.mediawristremote.phone.media.artworkCacheKey
import se.kvrgic.mediawristremote.phone.sync.MediaCommand
import se.kvrgic.mediawristremote.phone.sync.MediaConnectionStatus
import se.kvrgic.mediawristremote.phone.sync.MediaSessionListenerService
import se.kvrgic.mediawristremote.phone.sync.MediaStatePayload
import se.kvrgic.mediawristremote.phone.sync.MediaStatePublisher

class MainActivity : ComponentActivity() {
    private val sessionManager by lazy { getSystemService(MediaSessionManager::class.java) }
    private val listenerComponent by lazy { ComponentName(this, MediaSessionListenerService::class.java) }
    private var uiState by mutableStateOf(PhonePlayerUiState())

    private var controllers: List<MediaController> = emptyList()
    private val controllerCallbacks = HashMap<MediaController, MediaController.Callback>()
    private var isObservingSessions = false
    private val artworkByKey = HashMap<String, Bitmap?>()

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { refreshState() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val actions = PhoneActions(
            openSettings = ::openNotificationAccessSettings,
            refresh = ::refreshState,
            installOnWatch = { openPlayStoreOnWatch(this) },
            togglePlayback = { dispatch(MediaCommand.TOGGLE) },
            skipPrevious = { dispatch(MediaCommand.PREVIOUS) },
            skipNext = { dispatch(MediaCommand.NEXT) },
            selectSession = ::selectSession,
            setSkipButtonMode = ::setSkipButtonMode,
            setHiddenOnWatch = ::setHiddenOnWatch,
        )
        setContent {
            MediaWristRemoteTheme {
                PhoneApp(uiState = uiState, actions = actions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onDestroy() {
        if (isObservingSessions) sessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        observeControllers(emptyList())
        super.onDestroy()
    }

    private fun refreshState() {
        if (!NotificationAccess.isEnabled(this)) {
            observeControllers(emptyList())
            uiState = PhonePlayerUiState(playedApps = PhoneControlPreferences.playedApps(this))
            MediaStatePublisher.publish(this, MediaStatePayload(connectionStatus = MediaConnectionStatus.PERMISSION_REQUIRED))
            return
        }

        if (!isObservingSessions) {
            isObservingSessions = runCatching { sessionManager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent) }.isSuccess
        }

        val active = runCatching { sessionManager.getActiveSessions(listenerComponent) }.getOrDefault(emptyList())
        observeControllers(active)
        for (controller in active) {
            PhoneControlPreferences.rememberPlayedApp(
                context = this,
                packageName = controller.packageName,
                displayName = appNameFor(controller.packageName),
                observedActions = controller.playbackState?.actions ?: 0L,
            )
        }

        val selected = MediaControllerRegistry.preferredControllerFrom(active) ?: chooseBestController(active)
        MediaControllerRegistry.updateActiveController(selected)
        uiState = buildUiState(active, selected)
    }

    /** Every card shows live state, so each session gets a callback, not only the selected one. */
    private fun observeControllers(next: List<MediaController>) {
        for ((controller, callback) in controllerCallbacks) {
            controller.unregisterCallback(callback)
        }
        controllerCallbacks.clear()
        controllers = next
        for (controller in next) {
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) = refreshState()
                override fun onPlaybackStateChanged(state: PlaybackState?) = refreshState()
                override fun onSessionDestroyed() = refreshState()
            }
            controller.registerCallback(callback)
            controllerCallbacks[controller] = callback
        }
    }

    private fun buildUiState(active: List<MediaController>, selected: MediaController?): PhonePlayerUiState {
        val sessions = active.map(::toSessionUi)
        artworkByKey.keys.retainAll(active.map(::artworkKey).toSet())
        val playedApps = PhoneControlPreferences.playedApps(this)
        if (selected == null) {
            return PhonePlayerUiState(notificationAccessEnabled = true, sessions = sessions, playedApps = playedApps)
        }

        val playback = selected.playbackState
        val customActions = playback?.customActions.orEmpty().map { action ->
            CustomActionDiagnostic(
                label = action.name?.toString().orEmpty().ifBlank { "(no label)" },
                action = action.action,
                extras = action.extras.toExtrasSummary(),
            )
        }
        return PhonePlayerUiState(
            notificationAccessEnabled = true,
            sessions = sessions,
            selectedSessionId = selected.sessionId(),
            appLabel = appLabelFor(selected.packageName),
            appPackageName = selected.packageName,
            availableActions = playback?.actions ?: 0L,
            standardActionDiagnostics = playback?.actions.toStandardActionDiagnostics(),
            customActionDiagnostics = customActions,
            notificationActionDiagnostics = NotificationActionRegistry.actionTitles(selected.packageName),
            playedApps = playedApps,
            lastCommandRoute = CommandDiagnostics.lastRoute,
            artworkToken = artworkKey(selected),
        )
    }

    private fun toSessionUi(controller: MediaController): SessionUi {
        val metadata = controller.metadata
        val playback = controller.playbackState
        val appLabel = appLabelFor(controller.packageName)
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: appLabel.ifBlank { "Unknown track" }
        return SessionUi(
            id = controller.sessionId(),
            packageName = controller.packageName,
            appLabel = appLabel,
            title = title,
            artist = sanitizeSubtitle(metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST), controller.packageName),
            stateLabel = playback?.state.toPlaybackStateLabel(),
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            position = playback?.position ?: 0L,
            hiddenOnWatch = controller.packageName in PhoneControlPreferences.hiddenOnWatchPackages(this),
            skipButtonMode = PhoneControlPreferences.skipButtonMode(this, controller.packageName),
            artwork = artworkByKey.getOrPut(artworkKey(controller)) { metadata.artworkBitmap(this) },
            appIcon = appIconFor(controller.packageName),
        )
    }

    private fun artworkKey(controller: MediaController): String = "${controller.packageName}:${controller.metadata.artworkCacheKey()}"

    private fun openNotificationAccessSettings() = startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    private fun dispatch(command: MediaCommand) {
        val controller = MediaControllerRegistry.activeController ?: return
        MediaCommandDispatcher.dispatch(
            context = this,
            controller = controller,
            command = command,
            skipButtonMode = PhoneControlPreferences.skipButtonMode(this, controller.packageName),
            onStateMayHaveChanged = ::refreshState,
        )
    }

    private fun selectSession(sessionId: String) {
        val controller = controllers.firstOrNull { it.sessionId() == sessionId } ?: return
        MediaControllerRegistry.selectPreferredController(controller)
        MediaSessionListenerService.syncActiveSessionFromRegistry(this)
        refreshState()
    }

    private fun setSkipButtonMode(packageName: String?, mode: SkipButtonMode) {
        PhoneControlPreferences.setSkipButtonMode(this, packageName ?: MediaControllerRegistry.activeController?.packageName, mode)
        refreshState()
    }

    private fun setHiddenOnWatch(packageName: String, hidden: Boolean) {
        PhoneControlPreferences.setHiddenOnWatch(this, packageName, hidden)
        MediaSessionListenerService.syncActiveSessionFromRegistry(this)
        refreshState()
    }

    private fun chooseBestController(candidates: List<MediaController>): MediaController? {
        return candidates
            .filter { controller ->
                val state = controller.playbackState?.state
                state != null && state != PlaybackState.STATE_NONE
            }
            .maxByOrNull(::scoreController)
            ?: candidates.firstOrNull()
    }

    private fun scoreController(controller: MediaController): Int {
        val stateScore = when (controller.playbackState?.state) {
            PlaybackState.STATE_PLAYING -> 100
            PlaybackState.STATE_BUFFERING -> 80
            PlaybackState.STATE_PAUSED -> 60
            else -> 20
        }
        val metadataBonus = if (controller.metadata != null) 10 else 0
        return stateScore + metadataBonus
    }

    private fun appNameFor(packageName: String): String {
        return runCatching {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        }.getOrDefault(packageName)
    }

    /** Blank rather than a raw package name when the app has no readable label. */
    private fun appLabelFor(packageName: String): String = appNameFor(packageName).trim().takeIf { it != packageName }.orEmpty()

    private fun appIconFor(packageName: String): Bitmap? = runCatching { packageManager.getApplicationIcon(packageName).toBitmap(width = 96, height = 96) }.getOrNull()

    private fun MediaController.sessionId(): String = "$packageName:${sessionToken.hashCode()}"
}

private fun sanitizeSubtitle(raw: String?, packageName: String): String {
    val text = raw?.trim().orEmpty()
    val looksLikePackage = text.matches(Regex("^[a-zA-Z]\\w*(\\.[a-zA-Z]\\w*)+$"))
    return if (text == packageName || looksLikePackage) "" else text
}
private infix fun Long.hasAction(action: Long): Boolean = this and action != 0L

private fun Long?.toStandardActionDiagnostics(): List<String> {
    val actions = this ?: 0L
    return buildList {
        if (actions hasAction PlaybackState.ACTION_STOP) add("STOP (${PlaybackState.ACTION_STOP})")
        if (actions hasAction PlaybackState.ACTION_PAUSE) add("PAUSE (${PlaybackState.ACTION_PAUSE})")
        if (actions hasAction PlaybackState.ACTION_PLAY) add("PLAY (${PlaybackState.ACTION_PLAY})")
        if (actions hasAction PlaybackState.ACTION_REWIND) add("REWIND (${PlaybackState.ACTION_REWIND})")
        if (actions hasAction PlaybackState.ACTION_SKIP_TO_PREVIOUS) add("SKIP_TO_PREVIOUS (${PlaybackState.ACTION_SKIP_TO_PREVIOUS})")
        if (actions hasAction PlaybackState.ACTION_SKIP_TO_NEXT) add("SKIP_TO_NEXT (${PlaybackState.ACTION_SKIP_TO_NEXT})")
        if (actions hasAction PlaybackState.ACTION_FAST_FORWARD) add("FAST_FORWARD (${PlaybackState.ACTION_FAST_FORWARD})")
        if (actions hasAction PlaybackState.ACTION_SEEK_TO) add("SEEK_TO (${PlaybackState.ACTION_SEEK_TO})")
        if (actions hasAction PlaybackState.ACTION_PLAY_PAUSE) add("PLAY_PAUSE (${PlaybackState.ACTION_PLAY_PAUSE})")
        if (actions hasAction PlaybackState.ACTION_SET_RATING) add("SET_RATING (${PlaybackState.ACTION_SET_RATING})")
        if (actions hasAction PlaybackState.ACTION_PLAY_FROM_MEDIA_ID) add("PLAY_FROM_MEDIA_ID (${PlaybackState.ACTION_PLAY_FROM_MEDIA_ID})")
        if (actions hasAction PlaybackState.ACTION_PLAY_FROM_SEARCH) add("PLAY_FROM_SEARCH (${PlaybackState.ACTION_PLAY_FROM_SEARCH})")
        if (actions hasAction PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM) add("SKIP_TO_QUEUE_ITEM (${PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM})")
        if (actions hasAction PlaybackState.ACTION_PLAY_FROM_URI) add("PLAY_FROM_URI (${PlaybackState.ACTION_PLAY_FROM_URI})")
        if (actions hasAction PlaybackState.ACTION_PREPARE) add("PREPARE (${PlaybackState.ACTION_PREPARE})")
        if (actions hasAction PlaybackState.ACTION_PREPARE_FROM_MEDIA_ID) add("PREPARE_FROM_MEDIA_ID (${PlaybackState.ACTION_PREPARE_FROM_MEDIA_ID})")
        if (actions hasAction PlaybackState.ACTION_PREPARE_FROM_SEARCH) add("PREPARE_FROM_SEARCH (${PlaybackState.ACTION_PREPARE_FROM_SEARCH})")
        if (actions hasAction PlaybackState.ACTION_PREPARE_FROM_URI) add("PREPARE_FROM_URI (${PlaybackState.ACTION_PREPARE_FROM_URI})")
        if (actions hasAction PlaybackState.ACTION_SET_PLAYBACK_SPEED) add("SET_PLAYBACK_SPEED (${PlaybackState.ACTION_SET_PLAYBACK_SPEED})")
    }
}

@Suppress("DEPRECATION")
private fun Bundle?.toExtrasSummary(): String {
    if (this == null || isEmpty) return ""
    return keySet().sorted().joinToString { key -> "$key=${get(key)}" }
}

private fun Int?.toPlaybackStateLabel(): String {
    return when (this) {
        PlaybackState.STATE_PLAYING -> "Playing"
        PlaybackState.STATE_BUFFERING -> "Buffering"
        PlaybackState.STATE_PAUSED -> "Paused"
        PlaybackState.STATE_STOPPED -> "Stopped"
        PlaybackState.STATE_FAST_FORWARDING -> "Fast forwarding"
        PlaybackState.STATE_REWINDING -> "Rewinding"
        PlaybackState.STATE_SKIPPING_TO_NEXT -> "Skipping to next"
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS -> "Skipping to previous"
        PlaybackState.STATE_NONE -> "Inactive"
        null -> "Unknown state"
        else -> "Active"
    }
}
