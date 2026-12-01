package com.retrodeck.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.retrodeck.app.SkinPrefs
import com.retrodeck.app.media.MediaListenerService
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.ui.skins.Posture
import com.retrodeck.app.widget.RetroWidgetReceiver

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_DEMO, false) == true) PlayerRepository.startDemo()
        intent?.getStringExtra(EXTRA_SKIN)?.let { SkinPrefs.select(it) }

        setContent {
            val np by PlayerRepository.state.collectAsStateWithLifecycle()
            val demo by PlayerRepository.demoMode.collectAsStateWithLifecycle()
            val skinId by SkinPrefs.skinId.collectAsStateWithLifecycle()
            val lifecycle = LocalLifecycleOwner.current
            var accessGranted by remember { mutableStateOf(MediaListenerService.isAccessGranted(this)) }
            var posture by remember { mutableStateOf<FoldingFeature?>(null) }

            // Re-check access every time we come back from Settings.
            LaunchedEffect(lifecycle) {
                lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    accessGranted = MediaListenerService.isAccessGranted(this@MainActivity)
                }
            }
            // Hinge / fold tracking for flip & fold phones (no-op on regular phones).
            LaunchedEffect(lifecycle) {
                lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect { info ->
                        posture = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                    }
                }
            }

            PlayerScreen(
                np = np,
                skinId = skinId,
                fold = posture.toPosture(),
                accessGranted = accessGranted,
                demo = demo,
                onSelectSkin = SkinPrefs::select,
                onGrantAccess = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                onToggleDemo = { if (demo) PlayerRepository.stopDemo() else PlayerRepository.startDemo() },
                onAddWidget = if (canPinWidget) ({ pinWidget() }) else null,
            )
        }
    }

    private val canPinWidget: Boolean
        get() = AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported

    private fun pinWidget() {
        AppWidgetManager.getInstance(this).requestPinAppWidget(ComponentName(this, RetroWidgetReceiver::class.java), null, null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_SKIN)?.let { SkinPrefs.select(it) }
        if (intent.getBooleanExtra(EXTRA_DEMO, false)) PlayerRepository.startDemo()
    }

    companion object {
        /** Debug/testing helpers: `adb shell am start -n ... --es skin walktape --ez demo true` */
        const val EXTRA_SKIN = "skin"
        const val EXTRA_DEMO = "demo"
    }
}

private fun FoldingFeature?.toPosture(): Posture? {
    val f = this ?: return null
    if (f.state != FoldingFeature.State.HALF_OPENED) return null
    val b = f.bounds
    return if (f.orientation == FoldingFeature.Orientation.HORIZONTAL) {
        Posture.Tabletop(b.top.toFloat(), b.bottom.toFloat())
    } else {
        Posture.Book(b.left.toFloat(), b.right.toFloat())
    }
}
