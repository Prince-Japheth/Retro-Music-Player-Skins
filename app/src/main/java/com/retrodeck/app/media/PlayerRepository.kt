package com.retrodeck.app.media

import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single source of truth for "what's playing" shared by the app UI and the home screen widget.
 *
 * Real data comes from [MediaListenerService], which hands us the active [MediaController].
 * Commands go back through that controller, or fall back to system media key events so the
 * widget still works even before the listener has reconnected. Shuffle / repeat go through the
 * AndroidX compat controller (Spotify exposes them there), with a custom-action fallback.
 */
object PlayerRepository {

    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(NowPlaying.Empty)
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    private var controller: MediaController? = null
    private var controllerLabel: String? = null
    private var compat: MediaControllerCompat? = null
    private var appContext: Context? = null
    private var serial = 0
    private var lastTrackKey: String? = null

    private val compatCallback = object : MediaControllerCompat.Callback() {
        override fun onShuffleModeChanged(shuffleMode: Int) = republish()
        override fun onRepeatModeChanged(repeatMode: Int) = republish()
        override fun onSessionReady() = republish()
    }

    private fun republish() {
        publishFrom(controller, controllerLabel)
    }

    // ---------------------------------------------------------------- real sessions

    internal fun setListenerConnected(connected: Boolean, context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        _listenerConnected.value = connected
        if (!connected) attach(own, own?.let { OWN_LABEL })
    }

    /**
     * RetroDeck's own player (songs on the phone). With notification access the listener already watches every
     * session, ours included; without it, ours is attached directly so the skins still show it.
     */
    internal fun attachOwn(context: Context, token: android.media.session.MediaSession.Token) {
        appContext = context.applicationContext
        own?.unregisterCallback(ownCallback)
        own = MediaController(context.applicationContext, token).also { it.registerCallback(ownCallback, main) }
        if (!_listenerConnected.value) attach(own, OWN_LABEL)
    }

    private const val OWN_LABEL = "RetroDeck"
    private var own: MediaController? = null

    /** Keeps the skins in step with our own player when there's no listener to do it (no notification access). */
    private val ownCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onSessionDestroyed() {
            own?.unregisterCallback(this)
            own = null
            if (!_listenerConnected.value) attach(null, null)
        }
        private fun refresh() {
            if (!_listenerConnected.value) publishFrom(own, OWN_LABEL)
        }
    }

    internal fun attach(controller: MediaController?, label: String?) {
        if (controller?.sessionToken != this.controller?.sessionToken) {
            compat?.unregisterCallback(compatCallback)
            compat = null
            val ctx = appContext
            if (controller != null && ctx != null) {
                compat = runCatching {
                    MediaControllerCompat(ctx, MediaSessionCompat.Token.fromToken(controller.sessionToken)).also {
                        it.registerCallback(compatCallback, main)
                    }
                }.getOrNull()
            }
        }
        this.controller = controller
        this.controllerLabel = label
        publishFrom(controller, label)
    }

    internal fun publishFrom(controller: MediaController?, label: String?) {
        if (controller == null) {
            _state.value = NowPlaying.Empty
            lastTrackKey = null
            return
        }
        val meta = controller.metadata
        val pb = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty()
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val key = "$title|$artist|$album"
        if (key != lastTrackKey) {
            lastTrackKey = key
            serial++
        }
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val prevArt = _state.value.art
        val c = compat
        val shuffle = c?.shuffleMode?.let { it == PlaybackStateCompat.SHUFFLE_MODE_ALL || it == PlaybackStateCompat.SHUFFLE_MODE_GROUP } ?: false
        val repeat = when (c?.repeatMode) {
            PlaybackStateCompat.REPEAT_MODE_ONE -> Repeat.One
            PlaybackStateCompat.REPEAT_MODE_ALL, PlaybackStateCompat.REPEAT_MODE_GROUP -> Repeat.All
            else -> Repeat.Off
        }
        val playing = pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING
        if (playing) appContext?.let { LastSource.set(it, controller.packageName) }
        _state.value = NowPlaying(
            title = title,
            artist = artist,
            album = album,
            art = if (art != null) ArtCache.shrink(art) else if (_state.value.trackSerial == serial) prevArt else null,
            isPlaying = pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING,
            durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0) ?: 0L,
            positionMs = pb?.position ?: 0L,
            positionSampledAt = pb?.lastPositionUpdateTime?.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
            speed = pb?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            sourcePackage = controller.packageName,
            sourceLabel = label,
            trackSerial = serial,
            shuffle = shuffle,
            repeat = repeat,
        )
    }

    // ---------------------------------------------------------------- commands

    fun playPause(context: Context) {
        val c = controller
        val s = _state.value
        if (c != null && s.isPlaying) {
            c.transportControls.pause()
            return
        }
        val last = LastSource.get(context)
        // the shown session is the one last played (or we don't know better): just press its play
        if (c != null && s.hasTrack && (last == null || c.packageName == last)) {
            c.transportControls.play()
            return
        }
        resumeLast(context, last)
    }

    /**
     * Play with nothing (or the wrong app) on screen: wake the app the user last listened to. RetroDeck's own
     * player reloads its saved queue; another app gets play on its session if it still has one, otherwise a play key
     * that Android hands to that app's media-button receiver.
     */
    private fun resumeLast(context: Context, last: String?) {
        when {
            last == context.packageName -> LocalPlayer.resume(context)
            last != null -> MediaListenerService.liveSession(last)?.transportControls?.play()
                ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY)
            else -> controller?.transportControls?.play() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun pause(context: Context) {
        controller?.transportControls?.pause() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_PAUSE)
    }

    fun next(context: Context) {
        controller?.transportControls?.skipToNext() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previous(context: Context) {
        controller?.transportControls?.skipToPrevious() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun toggleShuffle() {
        val on = !_state.value.shuffle
        val c = compat
        if (c != null && c.shuffleMode != PlaybackStateCompat.SHUFFLE_MODE_INVALID) {
            c.transportControls.setShuffleMode(if (on) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE)
        } else if (!sendCustomAction("shuffle")) return
        _state.update { it.copy(shuffle = on) } // optimistic; the session confirms via callback
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeat) { Repeat.Off -> Repeat.All; Repeat.All -> Repeat.One; Repeat.One -> Repeat.Off }
        val c = compat
        if (c != null && c.repeatMode != PlaybackStateCompat.REPEAT_MODE_INVALID) {
            c.transportControls.setRepeatMode(
                when (next) { Repeat.Off -> PlaybackStateCompat.REPEAT_MODE_NONE; Repeat.All -> PlaybackStateCompat.REPEAT_MODE_ALL; Repeat.One -> PlaybackStateCompat.REPEAT_MODE_ONE },
            )
        } else if (!sendCustomAction("repeat")) return
        _state.update { it.copy(repeat = next) }
    }

    /** Players that don't expose shuffle/repeat modes often publish them as custom actions. */
    private fun sendCustomAction(keyword: String): Boolean {
        val c = controller ?: return false
        val action = c.playbackState?.customActions?.firstOrNull {
            it.action.contains(keyword, ignoreCase = true) || it.name.toString().contains(keyword, ignoreCase = true)
        } ?: return false
        c.transportControls.sendCustomAction(action, null)
        return true
    }

    fun seekTo(positionMs: Long) {
        val s = _state.value
        val target = if (s.durationMs > 0) positionMs.coerceIn(0, s.durationMs) else positionMs.coerceAtLeast(0)
        controller?.transportControls?.seekTo(target)
        _state.update { it.copy(positionMs = target, positionSampledAt = SystemClock.elapsedRealtime()) }
    }

    fun seekBy(deltaMs: Long) = seekTo(_state.value.livePosition() + deltaMs)

    fun volumeUp(context: Context) = adjustVolume(context, AudioManager.ADJUST_RAISE)
    fun volumeDown(context: Context) = adjustVolume(context, AudioManager.ADJUST_LOWER)

    private fun adjustVolume(context: Context, direction: Int) {
        val am = context.getSystemService(AudioManager::class.java)
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }

    private fun mediaKey(context: Context, code: Int) {
        val am = context.getSystemService(AudioManager::class.java)
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

}
