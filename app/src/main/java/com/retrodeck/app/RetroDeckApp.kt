package com.retrodeck.app

import android.app.Application
import android.content.Context
import android.os.SystemClock
import com.retrodeck.app.widget.WidgetClock
import com.retrodeck.app.media.AudioAnalyzer
import com.retrodeck.app.media.BatteryMonitor
import com.retrodeck.app.media.LyricsRepository
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.widget.RetroWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class RetroDeckApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        SkinPrefs.init(this)
        scope.launch(Dispatchers.IO) { com.retrodeck.app.ui.render.TactileEngine.init(this@RetroDeckApp) }
        BatteryMonitor.start(this)
        // Keep home screen widgets in sync with the track, skin, colorway and battery.
        scope.launch {
            combine(
                combine(PlayerRepository.state, SkinPrefs.skinId, SkinPrefs.variants, BatteryMonitor.state, SkinPrefs.customColors) { s, skin, v, b, c ->
                    listOf(s.title, s.artist, s.isPlaying, System.identityHashCode(s.art), skin, v[skin], s.shuffle, s.repeat, b, c[skin])
                },
                SkinPrefs.flags,
                LyricsRepository.state,
            ) { a, f, l -> listOf(a, f, l.key, l.status) }
                .distinctUntilChanged()
                .debounce(250)
                .collect {
                    runCatching { RetroWidget().updateAll(this@RetroDeckApp) }
                    if (android.os.Build.VERSION.SDK_INT >= 35) {
                        runCatching {
                            android.appwidget.AppWidgetManager.getInstance(this@RetroDeckApp).setWidgetPreview(
                                android.content.ComponentName(this@RetroDeckApp, com.retrodeck.app.widget.RetroWidgetReceiver::class.java),
                                android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                                RetroWidget.buildPreviewRemoteViews(this@RetroDeckApp),
                            )
                        }
                    }
                }
        }
        // The visualizer analyzer runs only while music plays.
        scope.launch {
            PlayerRepository.state.map { it.isPlaying }.distinctUntilChanged().collect { playing ->
                if (playing) AudioAnalyzer.start(this@RetroDeckApp) else { delay(1_500); if (!PlayerRepository.state.value.isPlaying) AudioAnalyzer.stop() }
            }
        }
        // Lyrics for The Daily Spin (page + widget) — fetched only while that skin is in use.
        scope.launch {
            combine(PlayerRepository.state, SkinPrefs.skinId) { s, skin -> if (skin == "dailyspin" && s.hasTrack) s else null }
                .distinctUntilChanged { a, b -> a?.title == b?.title && a?.artist == b?.artist }
                .collect { s -> if (s != null) LyricsRepository.load(s.title, s.artist, s.album, s.durationMs) }
        }
        // The Daily Spin widget prints lyrics with the sung line highlighted. Widgets can't tick on their
        // own, so redraw it exactly when the next line starts (synced lyrics), or at each estimated line
        // change (plain lyrics) — only while that skin is chosen, music plays and a widget exists.
        scope.launch {
            combine(PlayerRepository.state, SkinPrefs.skinId, LyricsRepository.state) { s, skin, ly -> Triple(s, skin, ly) }
                .collectLatest { (s, skin, ly) ->
                    if (skin != "dailyspin" || !s.isPlaying || ly.lines.isEmpty() || ly.key != LyricsRepository.keyOf(s.title, s.artist)) return@collectLatest
                    if (GlanceAppWidgetManager(this@RetroDeckApp).getGlanceIds(RetroWidget::class.java).isEmpty()) return@collectLatest
                    while (true) {
                        val pos = s.livePosition() + 300 // same lead the widget uses when picking the line
                        val nextAt = if (ly.synced.isNotEmpty()) {
                            ly.synced.firstOrNull { it.timeMs > pos }?.timeMs ?: break
                        } else {
                            if (s.durationMs <= 0) break
                            val per = s.durationMs.toFloat() / ly.plain.size
                            (((pos / per).toInt() + 1) * per).toLong().takeIf { it < s.durationMs } ?: break
                        }
                        delay((nextAt - pos).coerceAtLeast(120))
                        WidgetClock.tick.value = SystemClock.elapsedRealtime() // makes the live widget re-render
                        runCatching { RetroWidget().updateAll(this@RetroDeckApp) } // wakes it if its session had closed
                    }
                }
        }
        // While music plays, refresh the widget now and then so its clock and progress stay current.
        scope.launch {
            while (true) {
                delay(15_000)
                if (PlayerRepository.state.value.isPlaying) {
                    WidgetClock.tick.value = SystemClock.elapsedRealtime()
                    runCatching { RetroWidget().updateAll(this@RetroDeckApp) }
                }
            }
        }
    }
}

/** Which skin (and colorway per skin) is selected; shared between the app and the widget. */
object SkinPrefs {
    private const val FILE = "retrodeck"
    private const val KEY_SKIN = "skin"
    private const val VARIANT_PREFIX = "variant_"
    const val DEFAULT_SKIN = "console"

    private val _skinId = MutableStateFlow(DEFAULT_SKIN)
    val skinId: StateFlow<String> = _skinId.asStateFlow()
    private val _variants = MutableStateFlow<Map<String, Int>>(emptyMap())
    /** Selected colorway per skin; -1 means the user's custom color. */
    val variants: StateFlow<Map<String, Int>> = _variants.asStateFlow()
    private val _customColors = MutableStateFlow<Map<String, Int>>(emptyMap())
    /** Custom body color (ARGB) per skin. */
    val customColors: StateFlow<Map<String, Int>> = _customColors.asStateFlow()
    private const val CUSTOM_PREFIX = "custom_"
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        _skinId.value = prefs.getString(KEY_SKIN, DEFAULT_SKIN) ?: DEFAULT_SKIN
        _variants.value = prefs.all.filterKeys { it.startsWith(VARIANT_PREFIX) }
            .mapNotNull { (k, v) -> (v as? Int)?.let { k.removePrefix(VARIANT_PREFIX) to it } }.toMap()
        _flags.value = prefs.getStringSet(FLAGS, emptySet())?.toSet() ?: emptySet()
        _customColors.value = prefs.all.filterKeys { it.startsWith(CUSTOM_PREFIX) }
            .mapNotNull { (k, v) -> (v as? Int)?.let { k.removePrefix(CUSTOM_PREFIX) to it } }.toMap()
    }

    fun variantOf(id: String): Int = _variants.value[id] ?: 0

    private const val FLAGS = "flags"
    private val _flags = MutableStateFlow<Set<String>>(emptySet())
    /** Small on/off settings: "raw_<skin>" (plain cover art), "tips_<skin>" (tips seen), "ds_story" (newspaper shows its story instead of the lyrics, which are the default). */
    val flags: StateFlow<Set<String>> = _flags.asStateFlow()

    fun flag(key: String) = key in _flags.value

    fun setFlag(key: String, on: Boolean) {
        _flags.value = if (on) _flags.value + key else _flags.value - key
        appContext?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putStringSet(FLAGS, _flags.value)?.apply()
    }

    fun toggleFlag(key: String) = setFlag(key, !flag(key))

    fun select(id: String) {
        _skinId.value = id
        appContext?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString(KEY_SKIN, id)?.apply()
    }

    /** Saves a custom color for [id] and switches that skin to it. */
    fun setCustomColor(id: String, argb: Int) {
        _customColors.value = _customColors.value + (id to argb)
        appContext?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putInt(CUSTOM_PREFIX + id, argb)?.apply()
        selectVariant(id, -1)
    }

    fun selectVariant(id: String, variant: Int) {
        _variants.value = _variants.value + (id to variant)
        appContext?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putInt(VARIANT_PREFIX + id, variant)?.apply()
    }
}
