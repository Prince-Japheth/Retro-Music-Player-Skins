package com.retrodeck.app.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.retrodeck.app.SkinPrefs
import com.retrodeck.app.media.AudioAnalyzer
import com.retrodeck.app.media.MediaListenerService
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.ui.skins.Form
import com.retrodeck.app.widget.RetroWidgetReceiver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val audioPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && PlayerRepository.state.value.isPlaying) AudioAnalyzer.start(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // It's a now-playing display: keep the screen on while the app is open.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        goImmersive()
        handleExtras(intent)

        setContent {
            val np by PlayerRepository.state.collectAsStateWithLifecycle()
            val skinId by SkinPrefs.skinId.collectAsStateWithLifecycle()
            val variants by SkinPrefs.variants.collectAsStateWithLifecycle()
            val customs by SkinPrefs.customColors.collectAsStateWithLifecycle()
            val lifecycle = LocalLifecycleOwner.current
            var accessGranted by remember { mutableStateOf(MediaListenerService.isAccessGranted(this)) }
            var tabletop by remember { mutableStateOf<Form.Tabletop?>(null) }
            var audioGranted by remember { mutableStateOf(AudioAnalyzer.hasPermission(this)) }

            LaunchedEffect(lifecycle) {
                lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    accessGranted = MediaListenerService.isAccessGranted(this@MainActivity)
                    audioGranted = AudioAnalyzer.hasPermission(this@MainActivity)
                    if (audioGranted && PlayerRepository.state.value.isPlaying) AudioAnalyzer.start(this@MainActivity)
                }
            }
            // Hinge tracking for flip & fold phones (no-op on regular phones).
            LaunchedEffect(lifecycle) {
                lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect { info ->
                        val f = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                        tabletop = if (f != null && f.state == FoldingFeature.State.HALF_OPENED && f.orientation == FoldingFeature.Orientation.HORIZONTAL) {
                            Form.Tabletop(f.bounds.top.toFloat(), f.bounds.bottom.toFloat())
                        } else null
                    }
                }
            }

            PlayerScreen(
                np = np,
                skinId = skinId,
                variants = variants,
                customs = customs,
                tabletop = tabletop,
                accessGranted = accessGranted,
                audioGranted = audioGranted,
                onGrantAccess = { openAccessSettings() },
                onRequestAudio = { audioPermission.launch(Manifest.permission.RECORD_AUDIO) },
                onAddWidget = if (AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported) ({ pinWidget() }) else null,
            )
        }
    }

    private var accessWait: Job? = null

    /**
     * Opens Android's notification access switch, straight on RetroDeck's own page where the phone has one
     * (Android 11+) instead of the list of every app, and comes back by itself once it is switched on.
     */
    private fun openAccessSettings() {
        val listener = ComponentName(this, MediaListenerService::class.java)
        val opened = Build.VERSION.SDK_INT >= 30 && runCatching {
            startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString()),
            )
        }.isSuccess
        if (!opened) runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        accessWait?.cancel()
        if (MediaListenerService.isAccessGranted(this)) return
        accessWait = lifecycleScope.launch {
            repeat(240) {
                delay(500)
                if (MediaListenerService.isAccessGranted(this@MainActivity)) {
                    // Android allows this while the settings page is open on top of RetroDeck, and blocks it otherwise
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        startActivity(Intent(this@MainActivity, MainActivity::class.java))
                    }
                    return@launch
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goImmersive()
    }

    /** The whole phone face is the device, so hide the system bars (swipe to peek) and paint under the cutout. */
    private fun goImmersive() {
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun pinWidget() {
        val mgr = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, RetroWidgetReceiver::class.java)
        val preview = com.retrodeck.app.widget.RetroWidget.buildPreviewRemoteViews(this)
        com.retrodeck.app.widget.RetroWidget.pushSystemPreviewIfNeeded(this, preview, force = true)
        val extras = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, preview)
        }
        runCatching { mgr.requestPinAppWidget(provider, extras, null) }
            .onFailure { mgr.requestPinAppWidget(provider, null, null) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleExtras(intent)
    }

    private fun handleExtras(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(EXTRA_SKIN)?.let { SkinPrefs.select(it) }
        if (intent.getBooleanExtra(EXTRA_TIPS, false)) SkinPrefs.setFlag("tips_v2_" + SkinPrefs.skinId.value, false)
        if (intent.hasExtra(EXTRA_VARIANT)) SkinPrefs.selectVariant(SkinPrefs.skinId.value, intent.getIntExtra(EXTRA_VARIANT, 0))
    }

    companion object {
        /** Testing helpers: `adb shell am start -n ... --es skin walktape --ei variant 1` */
        const val EXTRA_SKIN = "skin"
        const val EXTRA_VARIANT = "variant"
        /** Replays the current skin's first-visit tips (`--ez tips true`). */
        const val EXTRA_TIPS = "tips"
    }
}
