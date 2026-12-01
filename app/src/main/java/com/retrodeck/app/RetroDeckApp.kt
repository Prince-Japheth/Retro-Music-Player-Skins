package com.retrodeck.app

import android.app.Application
import android.content.Context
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
        // Keep home screen widgets in sync with the current track + chosen skin.
        scope.launch {
            combine(PlayerRepository.state, SkinPrefs.skinId) { s, skin ->
                listOf(s.title, s.artist, s.isPlaying, System.identityHashCode(s.art), skin, s.isDemo)
            }
                .distinctUntilChanged()
                .debounce(250)
                .collect { runCatching { RetroWidget().updateAll(this@RetroDeckApp) } }
        }
    }
}

/** Which skin is selected; shared between the app and the widget. */
object SkinPrefs {
    private const val FILE = "retrodeck"
    private const val KEY_SKIN = "skin"
    const val DEFAULT_SKIN = "clickpod"

    private val _skinId = MutableStateFlow(DEFAULT_SKIN)
    val skinId: StateFlow<String> = _skinId.asStateFlow()
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        _skinId.value = read(context)
    }

    fun read(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_SKIN, DEFAULT_SKIN) ?: DEFAULT_SKIN

    fun select(id: String) {
        _skinId.value = id
        appContext?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString(KEY_SKIN, id)?.apply()
    }
}
