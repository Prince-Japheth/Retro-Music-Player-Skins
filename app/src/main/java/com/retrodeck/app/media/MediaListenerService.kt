package com.retrodeck.app.media

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat

/**
 * Granting "notification access" lets this service see the phone's active media sessions.
 * We never read notification contents — only MediaSessionManager's active sessions, which
 * gives title / artist / art / playback state and lets us send play, pause, skip, seek.
 */
class MediaListenerService : NotificationListenerService() {

    private val main = Handler(Looper.getMainLooper())
    private var sessionManager: MediaSessionManager? = null
    private val watched = mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private var current: MediaController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        rewatch(list.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val msm = getSystemService(MediaSessionManager::class.java)
        sessionManager = msm
        val component = ComponentName(this, MediaListenerService::class.java)
        PlayerRepository.setListenerConnected(true, this)
        try {
            msm.addOnActiveSessionsChangedListener(sessionsListener, component, main)
            rewatch(msm.getActiveSessions(component))
        } catch (e: SecurityException) {
            PlayerRepository.setListenerConnected(false)
        }
    }

    override fun onListenerDisconnected() {
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        clearWatched()
        PlayerRepository.setListenerConnected(false)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        clearWatched()
        super.onDestroy()
    }

    private fun clearWatched() {
        watched.values.forEach { (c, cb) -> c.unregisterCallback(cb) }
        watched.clear()
        current = null
    }

    private fun rewatch(controllers: List<MediaController>) {
        val tokens = controllers.map { it.sessionToken }.toSet()
        // Drop sessions that went away.
        watched.keys.filter { it !in tokens }.forEach { t -> watched.remove(t)?.let { (c, cb) -> c.unregisterCallback(cb) } }
        // Watch new ones so we notice when another player starts.
        controllers.forEach { c ->
            if (c.sessionToken !in watched) {
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) = onSessionChanged(c)
                    override fun onMetadataChanged(metadata: MediaMetadata?) = onSessionChanged(c)
                    override fun onSessionDestroyed() = rewatch(watched.values.map { it.first }.filter { it !== c })
                }
                c.registerCallback(cb, main)
                watched[c.sessionToken] = c to cb
            }
        }
        pick()
    }

    private fun onSessionChanged(c: MediaController) {
        if (c.sessionToken == current?.sessionToken && isPlaying(current) == isPlaying(c)) {
            PlayerRepository.publishFrom(c, labelFor(c.packageName))
        } else pick()
    }

    /** Prefer whatever is actually playing; otherwise Spotify; otherwise the most recent session. */
    private fun pick() {
        val all = watched.values.map { it.first }
        val chosen = all.firstOrNull { isPlaying(it) }
            ?: all.firstOrNull { it.sessionToken == current?.sessionToken }
            ?: all.firstOrNull { it.packageName == SPOTIFY }
            ?: all.firstOrNull()
        current = chosen
        PlayerRepository.attach(chosen, chosen?.let { labelFor(it.packageName) })
    }

    private fun isPlaying(c: MediaController?) = c?.playbackState?.state == PlaybackState.STATE_PLAYING

    private fun labelFor(pkg: String): String = try {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        pkg
    }

    /** A live session of [pkg], even a paused one the picker isn't showing. */
    private fun sessionOf(pkg: String): MediaController? = try {
        sessionManager?.getActiveSessions(ComponentName(this, MediaListenerService::class.java))?.firstOrNull { it.packageName == pkg }
    } catch (e: SecurityException) {
        null
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        @Volatile private var instance: MediaListenerService? = null

        /** Finds [pkg]'s session through the connected listener (null without notification access). */
        fun liveSession(pkg: String): MediaController? = instance?.sessionOf(pkg)

        const val SPOTIFY = "com.spotify.music"

        fun isAccessGranted(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }
}
