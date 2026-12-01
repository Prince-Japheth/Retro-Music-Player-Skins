package com.retrodeck.app.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.retrodeck.app.SkinPrefs
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.ui.MainActivity
import com.retrodeck.app.ui.skins.SkinCatalog
import com.retrodeck.app.ui.skins.WidgetFont
import com.retrodeck.app.ui.skins.WidgetStyle

/**
 * Home-screen player that wears the same skin as the app.
 * Widgets can't animate smoothly, so it shows the skin's colors, type and art with tap controls.
 */
class RetroWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // Collected (not snapshotted) so a live widget session follows track + skin changes.
            val np by PlayerRepository.state.collectAsState()
            val skinId by SkinPrefs.skinId.collectAsState()
            val skin = SkinCatalog.byId(skinId)
            val art = remember(np.art) { np.art?.let { widgetArt(it) } }
            Content(skin.name, skin.widget, np, art)
        }
    }

    private fun widgetArt(src: Bitmap): Bitmap {
        val max = 180
        if (src.width <= max && src.height <= max) return src
        val s = max.toFloat() / maxOf(src.width, src.height)
        return Bitmap.createScaledBitmap(src, (src.width * s).toInt().coerceAtLeast(1), (src.height * s).toInt().coerceAtLeast(1), true)
    }

    @Composable
    private fun Content(skinName: String, st: WidgetStyle, np: NowPlaying, art: Bitmap?) {
        val size = LocalSize.current
        val font = when (st.font) { WidgetFont.Mono -> FontFamily.Monospace; WidgetFont.Serif -> FontFamily.Serif; WidgetFont.Sans -> FontFamily.SansSerif }
        val ink = ColorProvider(st.screenInk)
        val compact = size.height < 100.dp
        val showArt = size.width >= 220.dp && !compact

        Column(
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(st.body)
                .padding(10.dp)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            // "screen"
            Row(
                GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(12.dp)
                    .background(st.screen)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showArt) {
                    val artSize = (size.height - 70.dp).coerceIn(40.dp, 120.dp)
                    if (art != null) {
                        Image(ImageProvider(art), "Album art", GlanceModifier.size(artSize).cornerRadius(6.dp), contentScale = ContentScale.Crop)
                    } else {
                        Box(GlanceModifier.size(artSize).cornerRadius(6.dp).background(st.accent), contentAlignment = Alignment.Center) {
                            Text("♪", style = TextStyle(color = ColorProvider(st.screen), fontSize = 28.sp))
                        }
                    }
                    Spacer(GlanceModifier.width(10.dp))
                }
                Column(GlanceModifier.defaultWeight()) {
                    Text(
                        if (np.hasTrack) np.title else "Nothing playing",
                        style = TextStyle(color = ink, fontSize = if (compact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, fontFamily = font),
                        maxLines = 1,
                    )
                    Text(
                        if (np.hasTrack) np.artist else "Open Spotify to start",
                        style = TextStyle(color = ink, fontSize = 12.sp, fontFamily = font),
                        maxLines = 1,
                    )
                    if (!compact) {
                        Text(
                            skinName.uppercase() + if (np.isPlaying) "  ▶" else "  ❚❚",
                            style = TextStyle(color = ColorProvider(st.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = font),
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(GlanceModifier.height(8.dp))
            // buttons
            Row(GlanceModifier.fillMaxWidth().height(if (compact) 34.dp else 42.dp), verticalAlignment = Alignment.CenterVertically) {
                WidgetButton("◀◀", st, false, actionRunCallback<PreviousAction>(), GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                WidgetButton(if (np.isPlaying) "❚❚" else "▶", st, true, actionRunCallback<PlayPauseAction>(), GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                WidgetButton("▶▶", st, false, actionRunCallback<NextAction>(), GlanceModifier.defaultWeight())
            }
        }
    }

    @Composable
    private fun WidgetButton(label: String, st: WidgetStyle, primary: Boolean, action: androidx.glance.action.Action, modifier: GlanceModifier) {
        Box(
            modifier
                .fillMaxHeight()
                .cornerRadius(10.dp)
                .background(if (primary) st.accent else st.buttonFace)
                .clickable(action),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = TextStyle(color = ColorProvider(if (primary) Color.White else st.buttonInk), fontSize = 16.sp, fontWeight = FontWeight.Bold))
        }
    }

    companion object {
        private val SMALL = DpSize(160.dp, 80.dp)
        private val MEDIUM = DpSize(250.dp, 110.dp)
        private val LARGE = DpSize(300.dp, 180.dp)
    }
}

class RetroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RetroWidget()
}

class PlayPauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) =
        PlayerRepository.playPause(context)
}

class NextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) =
        PlayerRepository.next(context)
}

class PreviousAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) =
        PlayerRepository.previous(context)
}
