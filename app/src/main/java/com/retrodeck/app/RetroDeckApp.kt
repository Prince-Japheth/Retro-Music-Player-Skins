package com.retrodeck.app

import android.app.Application
import android.content.Context
import com.retrodeck.app.media.BatteryMonitor
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.widget.RetroWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class RetroDeckApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        SkinPrefs.init(this)
        BatteryMonitor.start(this)
        // Keep home screen widgets in sync with the track, skin, colorway and battery.
        scope.launch {
            combine(PlayerRepository.state, SkinPrefs.skinId, SkinPrefs.variants, BatteryMonitor.state, SkinPrefs.customColors) { s, skin, v, b, c ->
                listOf(s.title, s.artist, s.isPlaying, System.identityHashCode(s.art), skin, v[skin], s.isDemo, s.shuffle, s.repeat, b, c[skin])
            }
                .distinctUntilChanged()
                .debounce(250)
                .collect { runCatching { RetroWidget().updateAll(this@RetroDeckApp) } }
        }
        // While music plays, refresh the widget now and then so its clock and progress stay current.
        scope.launch {
            while (true) {
                delay(15_000)
                if (PlayerRepository.state.value.isPlaying) runCatching { RetroWidget().updateAll(this@RetroDeckApp) }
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
        _customColors.value = prefs.all.filterKeys { it.startsWith(CUSTOM_PREFIX) }
            .mapNotNull { (k, v) -> (v as? Int)?.let { k.removePrefix(CUSTOM_PREFIX) to it } }.toMap()
    }

    fun variantOf(id: String): Int = _variants.value[id] ?: 0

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
