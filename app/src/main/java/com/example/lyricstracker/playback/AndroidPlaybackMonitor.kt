package com.example.lyricstracker.playback

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AndroidPlaybackMonitor(
    private val context: Context
) : PlaybackMonitor {

    override fun observeActivePlayback(): Flow<PlaybackSnapshot?> = callbackFlow {
        val sessionManager = context.getSystemService(MediaSessionManager::class.java)
        val listenerComponent = ComponentName(context, PlaybackNotificationListenerService::class.java)
        val handler = Handler(Looper.getMainLooper())
        var currentController: MediaController? = null
        var bindToCurrentSession: () -> Unit = {}

        val controllerCallback = object : MediaController.Callback() {
            override fun onMetadataChanged(metadata: MediaMetadata?) {
                trySend(snapshotOf(currentController))
            }

            override fun onPlaybackStateChanged(state: PlaybackState?) {
                trySend(snapshotOf(currentController))
            }

            override fun onSessionDestroyed() {
                bindToCurrentSession()
            }
        }

        fun MediaController?.detach() {
            this?.unregisterCallback(controllerCallback)
        }

        fun MediaController?.attach() {
            this?.registerCallback(controllerCallback, handler)
        }

        fun chooseController(): MediaController? {
            val controllers = sessionManager?.getActiveSessions(listenerComponent).orEmpty()
            return controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: controllers.firstOrNull()
        }

        bindToCurrentSession = {
            val newController = chooseController()
            if (newController?.sessionToken != currentController?.sessionToken) {
                currentController.detach()
                currentController = newController
                currentController.attach()
            }
            trySend(snapshotOf(currentController))
        }

        val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener {
            bindToCurrentSession()
        }

        sessionManager?.addOnActiveSessionsChangedListener(
            activeSessionsListener,
            listenerComponent,
            handler
        )
        bindToCurrentSession()

        val tickerJob = launch {
            while (isActive) {
                delay(750)
                trySend(snapshotOf(currentController))
            }
        }

        awaitClose {
            tickerJob.cancel()
            currentController.detach()
            sessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
    }

    private fun snapshotOf(controller: MediaController?): PlaybackSnapshot? {
        controller ?: return null
        val metadata = controller.metadata ?: return null
        val playbackState = controller.playbackState ?: return null
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_AUTHOR)
            ?: ""

        if (title.isBlank() || artist.isBlank()) {
            return null
        }

        return PlaybackSnapshot(
            playerPackage = controller.packageName,
            title = title,
            artist = artist,
            isPlaying = playbackState.state == PlaybackState.STATE_PLAYING,
            positionMs = currentPosition(playbackState),
            durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        )
    }

    private fun currentPosition(state: PlaybackState): Long {
        if (state.state != PlaybackState.STATE_PLAYING) {
            return state.position.coerceAtLeast(0L)
        }

        val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
        val adjusted = state.position + (elapsed * state.playbackSpeed).toLong()
        return adjusted.coerceAtLeast(0L)
    }
}
