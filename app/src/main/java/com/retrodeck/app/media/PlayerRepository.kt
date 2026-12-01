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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single source of truth for "what's playing" shared by the app UI and the home screen widget.
 *
 * Real data comes from [MediaListenerService], which hands us the active [MediaController].
 * Commands go back through that controller, or fall back to system media key events so the
 * widget still works even before the listener has reconnected. Shuffle / repeat go through the
 * AndroidX compat controller (Spotify exposes them there), with a custom-action fallback.
 */
object PlayerRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(NowPlaying.Empty)
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    private val _demoMode = MutableStateFlow(false)
    val demoMode: StateFlow<Boolean> = _demoMode.asStateFlow()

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
        if (!_demoMode.value) publishFrom(controller, controllerLabel)
    }

    // ---------------------------------------------------------------- real sessions

    internal fun setListenerConnected(connected: Boolean, context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        _listenerConnected.value = connected
        if (!connected) attach(null, null)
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
        if (_demoMode.value && controller != null && controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
            stopDemo()
        }
        publishFrom(controller, label)
    }

    internal fun publishFrom(controller: MediaController?, label: String?) {
        if (_demoMode.value) return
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
        if (_demoMode.value) return demoToggle()
        val c = controller
        if (c != null) {
            if (_state.value.isPlaying) c.transportControls.pause() else c.transportControls.play()
        } else mediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun pause(context: Context) {
        if (_demoMode.value) { if (_state.value.isPlaying) demoToggle(); return }
        controller?.transportControls?.pause() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_PAUSE)
    }

    fun next(context: Context) {
        if (_demoMode.value) return demoSkip(+1)
        controller?.transportControls?.skipToNext() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previous(context: Context) {
        if (_demoMode.value) return demoSkip(-1)
        controller?.transportControls?.skipToPrevious() ?: mediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun toggleShuffle() {
        val on = !_state.value.shuffle
        if (_demoMode.value) { _state.update { it.copy(shuffle = on) }; return }
        val c = compat
        if (c != null && c.shuffleMode != PlaybackStateCompat.SHUFFLE_MODE_INVALID) {
            c.transportControls.setShuffleMode(if (on) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE)
        } else if (!sendCustomAction("shuffle")) return
        _state.update { it.copy(shuffle = on) } // optimistic; the session confirms via callback
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeat) { Repeat.Off -> Repeat.All; Repeat.All -> Repeat.One; Repeat.One -> Repeat.Off }
        if (_demoMode.value) { _state.update { it.copy(repeat = next) }; return }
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
        if (!_demoMode.value) controller?.transportControls?.seekTo(target)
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

    // ---------------------------------------------------------------- demo mode
    // Lets people (and us, on an emulator without Spotify) see every skin animate.

    private data class DemoTrack(val title: String, val artist: String, val album: String, val seconds: Int)

    private val demoTracks = listOf(
        DemoTrack("Midnight Cassette", "The Tape Hiss", "Side A", 214),
        DemoTrack("Click Wheel Love", "Polyphonic Kids", "Scroll Season", 187),
        DemoTrack("Eight Bit Heart", "Chiptune Collective", "Cartridge Dreams", 162),
        DemoTrack("Rewind (It Back)", "Analog Avenue", "Warm Static", 241),
        DemoTrack("Front Page News", "The Headliners", "Extra! Extra!", 199),
    )
    private var demoIndex = 0
    private var demoJob: Job? = null

    fun startDemo() {
        if (_demoMode.value) return
        _demoMode.value = true
        demoIndex = 0
        loadDemo(playing = true)
        demoJob = scope.launch {
            while (isActive) {
                delay(500)
                val s = _state.value
                if (s.isPlaying && s.durationMs > 0 && s.livePosition() >= s.durationMs) {
                    if (s.repeat == Repeat.One) seekTo(0) else demoSkip(+1)
                }
            }
        }
    }

    fun stopDemo() {
        if (!_demoMode.value) return
        demoJob?.cancel()
        _demoMode.value = false
        lastTrackKey = null
        publishFrom(controller, controllerLabel)
    }

    private fun loadDemo(playing: Boolean) {
        val t = demoTracks[demoIndex]
        val prev = _state.value
        serial++
        _state.value = NowPlaying(
            title = t.title, artist = t.artist, album = t.album, art = DemoArt.cover(demoIndex, t.album),
            isPlaying = playing, durationMs = t.seconds * 1000L, positionMs = 0L,
            positionSampledAt = SystemClock.elapsedRealtime(),
            sourcePackage = null, sourceLabel = "Demo", isDemo = true, trackSerial = serial,
            shuffle = prev.isDemo && prev.shuffle, repeat = if (prev.isDemo) prev.repeat else Repeat.Off,
        )
    }

    private fun demoToggle() {
        val s = _state.value
        val now = SystemClock.elapsedRealtime()
        _state.value = s.copy(isPlaying = !s.isPlaying, positionMs = s.livePosition(now), positionSampledAt = now)
    }

    private fun demoSkip(dir: Int) {
        val s = _state.value
        if (dir < 0 && s.livePosition() > 3_000) {
            seekTo(0); return
        }
        demoIndex = if (s.shuffle && dir > 0) (demoIndex + 1 + (0 until demoTracks.size - 1).random()) % demoTracks.size
        else (demoIndex + dir).mod(demoTracks.size)
        loadDemo(playing = s.isPlaying || dir > 0)
    }
}
