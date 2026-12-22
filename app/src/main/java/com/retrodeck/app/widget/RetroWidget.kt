package com.retrodeck.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.glance.appwidget.AndroidRemoteViews
import com.retrodeck.app.R
import com.retrodeck.app.media.BatteryMonitor
import com.retrodeck.app.ui.skins.WidgetAnim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import com.retrodeck.app.SkinPrefs
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.ui.MainActivity
import com.retrodeck.app.ui.skins.Skin
import com.retrodeck.app.ui.skins.SkinCatalog
import com.retrodeck.app.ui.skins.WidgetFrame

/**
 * Home-screen widget drawn as a miniature of the selected device. Widgets can't run custom drawing,
 * so the device is painted into a bitmap with the same renderer the app uses, and invisible tap
 * targets are laid exactly over its buttons.
 */
open class RetroWidget : GlanceAppWidget(errorUiLayout = R.layout.widget_preview) {

    // Exact: the bitmap and its tap targets must be laid out at the widget's real size, or they drift apart.
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content() }
    }

    @Composable
    private fun Content() {
        val np by PlayerRepository.state.collectAsState()
        // Read so that time-based content (lyrics line, clock, progress) re-renders on each tick.
        // .value is read here on purpose: that read is what makes each tick trigger a re-render.
        @Suppress("UNUSED_VARIABLE") val tick = WidgetClock.tick.collectAsState().value
        val skinId by SkinPrefs.skinId.collectAsState()
        val variants by SkinPrefs.variants.collectAsState()
        val skin = SkinCatalog.byId(skinId)
        val variant = variants[skin.id] ?: 0
        val customs by SkinPrefs.customColors.collectAsState()
        val flags by SkinPrefs.flags.collectAsState()
        val custom = com.retrodeck.app.ui.skins.resolveBodyColor(variant, customs[skin.id], np.art)
        val size = LocalSize.current
        val context = LocalContext.current
        val density = context.resources.displayMetrics.density
        // Render at device resolution, capped so the bitmap stays within RemoteViews limits.
        val safeW = size.width.value.takeIf { it.isFinite() && it > 10f } ?: 300f
        val safeH = size.height.value.takeIf { it.isFinite() && it > 10f } ?: 125f
        val pxPerDp = minOf(density, 800f / safeW, 420f / safeH).coerceAtLeast(0.5f)
        val w = (safeW * pxPerDp).coerceAtLeast(64f)
        val h = (safeH * pxPerDp).coerceAtLeast(64f)
        // "Rotate widget": lay the device out sideways and turn it, so it fills a tall widget
        val turned = WidgetTurn.applies(skin.id, flags, w, h)
        val lw = if (turned) h else w
        val lh = if (turned) w else h
        val layoutGeo = skin.widgetLayout(lw, lh)
        val geo = if (turned) WidgetTurn.geometry(layoutGeo, lh) else layoutGeo
        val battery by BatteryMonitor.state.collectAsState()
        val base = WidgetFrame(np, variant, np.art, layoutGeo, battery = battery, custom = custom, rawArt = "raw_${skin.id}" in flags)
        val bmp = runCatching { render(skin, base, w, h, turned) }.getOrElse { ImageBitmap(1, 1).asAndroidBitmap() }
        val anims = if (np.isPlaying) listOfNotNull(skin.widgetAnim) + skin.widgetExtraAnims else emptyList()
        val loops = runCatching { renderFrames(context, skin, base, anims, w, h, turned) }.getOrDefault(emptyList())

        Box(GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>())) {
            Image(ImageProvider(bmp), describe(np, skin), GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            loops.forEach { (region, list) ->
                val rw = (region.width / pxPerDp)
                val rh = (region.height / pxPerDp)
                if (rw.isFinite() && rh.isFinite() && rw >= 1f && rh >= 1f) {
                    val rv = RemoteViews(context.packageName, R.layout.widget_flipper)
                    rv.removeAllViews(R.id.flipper) // the launcher reuses flippers; drop the previous frames
                    list.forEach { f ->
                        val fv = RemoteViews(context.packageName, R.layout.widget_frame)
                        fv.setImageViewBitmap(R.id.frame, f)
                        rv.addView(R.id.flipper, fv)
                    }
                    Box(GlanceModifier.padding(start = (region.left / pxPerDp).coerceAtLeast(0f).dp, top = (region.top / pxPerDp).coerceAtLeast(0f).dp)) {
                        AndroidRemoteViews(rv, GlanceModifier.size(rw.dp, rh.dp))
                    }
                }
            }
            val actions: List<Action> = listOf(actionRunCallback<PreviousAction>(), actionRunCallback<PlayPauseAction>(), actionRunCallback<NextAction>())
            geo.buttons.take(3).forEachIndexed { i, r ->
                val bw = r.width / pxPerDp
                val bh = r.height / pxPerDp
                if (bw.isFinite() && bh.isFinite() && bw >= 1f && bh >= 1f) {
                    Box(GlanceModifier.padding(start = (r.left / pxPerDp).coerceAtLeast(0f).dp, top = (r.top / pxPerDp).coerceAtLeast(0f).dp)) {
                        Box(GlanceModifier.size(bw.dp, bh.dp).clickable(actions[i])) {}
                    }
                }
            }
        }
    }

    private fun describe(np: NowPlaying, skin: Skin) =
        if (np.hasTrack) "${skin.name}: ${np.title} by ${np.artist}" else "${skin.name}: nothing playing"

    /**
     * Pre-renders each moving part of the device as a short loop the launcher flips through.
     * Frames carry the real audio levels captured over the last moments, so meters and woofers
     * replay the actual music. All loops share one memory budget (scaled down together if needed).
     */
    private fun renderFrames(context: Context, skin: Skin, base: WidgetFrame, anims: List<WidgetAnim>, w: Float, h: Float, turned: Boolean = false): List<Pair<Rect, List<Bitmap>>> {
        if (anims.isEmpty()) return emptyList()
        // the device is laid out at lw x lh; when turned, w x h is the tall widget it ends up on
        val lw = if (turned) h else w
        val lh = if (turned) w else h
        val layoutRegions = anims.map { a ->
            val r = a.region(base.geo, lw, lh).intersect(Rect(0f, 0f, lw, lh))
            Rect(r.left.toInt().toFloat(), r.top.toInt().toFloat(), r.right.toInt().toFloat(), r.bottom.toInt().toFloat())
        }
        val regions = if (turned) layoutRegions.map { WidgetTurn.rect(it, lh) } else layoutRegions
        val dm = context.resources.displayMetrics
        // System cap is screen-size x 4 bytes x 1.5. Glance sends the widget for portrait *and* landscape,
        // so keep each orientation well under half of it.
        val budget = minOf(2_200_000L, dm.widthPixels.toLong() * dm.heightPixels * 4 * 3 / 2 / 4)
        val room = (budget - w.toLong() * h.toLong() * 4).coerceAtLeast(0)
        val need = anims.indices.sumOf { i -> regions[i].width.toLong() * regions[i].height.toLong() * 4 * anims[i].frames }
        if (need <= 0) return emptyList()
        val scale = kotlin.math.sqrt(room.toDouble() / need).coerceAtMost(1.0).toFloat()
        if (scale < 0.3f) return emptyList()
        val history = com.retrodeck.app.media.AudioAnalyzer.recent(anims.maxOf { it.frames }.coerceAtMost(16))
        return anims.indices.mapNotNull { ai ->
            val anim = anims[ai]
            val region = regions[ai]
            if (region.width < 2 || region.height < 2) return@mapNotNull null
            val n = anim.frames
            val fw = (region.width * scale).toInt().coerceAtLeast(1)
            val fh = (region.height * scale).toInt().coerceAtLeast(1)
            var beats = 0
            var armed = true
            val frames = List(n) { k ->
                val lv = history?.let { it[k % it.size] }
                if (lv != null) {
                    val b = com.retrodeck.app.media.AudioAnalyzer.bass(lv)
                    if (armed && b > 0.62f) { beats++; armed = false } else if (b < 0.42f) armed = true
                }
                val f = WidgetFrame(
                    base.np, base.variant, base.art, base.geo, t = k * anim.dt, timeMs = k * 110L, battery = base.battery,
                    custom = base.custom, levels = lv, beatIndex = beats, phase = k.toFloat() / n, rawArt = base.rawArt,
                )
                val img = ImageBitmap(fw, fh)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(lw, lh)) {
                    scale(scale, scale, Offset.Zero) {
                        translate(-region.left, -region.top) {
                            if (turned) with(WidgetTurn) { turned(lh) { skin.widget(this, f) } } else skin.widget(this, f)
                        }
                    }
                }
                img.asAndroidBitmap()
            }
            region to frames
        }
    }

    private fun render(skin: Skin, frame: WidgetFrame, w: Float, h: Float, turned: Boolean = false): Bitmap {
        val img = ImageBitmap(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1))
        val lw = if (turned) h else w
        val lh = if (turned) w else h
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(lw, lh)) {
            if (turned) with(WidgetTurn) { turned(lh) { skin.widget(this, frame) } } else skin.widget(this, frame)
        }
        return img.asAndroidBitmap()
    }

    companion object {
        private fun previewSizePx(context: Context): Pair<Float, Float> {
            val mgr = android.appwidget.AppWidgetManager.getInstance(context)
            val provider = android.content.ComponentName(context, RetroWidgetReceiver::class.java)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrNull() ?: intArrayOf()
            var placedAspect: Float? = null
            for (id in ids) {
                val opts = mgr.getAppWidgetOptions(id)
                val minW = opts.getInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                val maxH = opts.getInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                if (minW > 40 && maxH > 40) {
                    val ratio = minW.toFloat() / maxH.toFloat()
                    if (ratio in 1.1f..2.25f) {
                        placedAspect = ratio
                        break
                    }
                }
            }
            val aspect = placedAspect ?: run {
                val dm = context.resources.displayMetrics
                val widthDp = dm.widthPixels / dm.density
                val heightDp = dm.heightPixels / dm.density
                val estW = (widthDp - 32f).coerceAtLeast(250f)
                val estH = (heightDp * 0.242f).coerceIn(175f, 235f)
                (estW / estH).coerceIn(1.55f, 1.85f)
            }
            val w = 540f
            val h = (w / aspect).coerceIn(270f, 420f)
            return w to h
        }

        fun buildPreviewRemoteViews(context: Context): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_preview)
            runCatching {
                val rawNp = PlayerRepository.state.value
                val skinId = SkinPrefs.skinId.value
                val skin = SkinCatalog.byId(skinId)
                val variant = SkinPrefs.variantOf(skin.id)
                val np = if (rawNp.hasTrack) {
                    rawNp
                } else {
                    NowPlaying(
                        title = skin.name,
                        artist = skin.inspiredBy,
                        album = "RetroDeck",
                        isPlaying = true,
                        positionMs = 68_000L,
                        durationMs = 204_000L,
                    )
                }
                val custom = com.retrodeck.app.ui.skins.resolveBodyColor(variant, SkinPrefs.customColors.value[skin.id], np.art)
                val rawArt = "raw_${skin.id}" in SkinPrefs.flags.value
                val (w, h) = previewSizePx(context)
                val geo = skin.widgetLayout(w, h)
                val frame = WidgetFrame(np, variant, np.art, geo, battery = BatteryMonitor.state.value, custom = custom, rawArt = rawArt)
                val img = ImageBitmap(w.toInt(), h.toInt())
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(w, h)) {
                    skin.widget(this, frame)
                }
                rv.setImageViewBitmap(R.id.preview_image, img.asAndroidBitmap())
            }
            return rv
        }

        fun pushSystemPreviewIfNeeded(context: Context, rv: RemoteViews? = null, force: Boolean = false) {
            if (android.os.Build.VERSION.SDK_INT < 35) return
            runCatching {
                val mgr = android.appwidget.AppWidgetManager.getInstance(context)
                val provider = android.content.ComponentName(context, RetroWidgetReceiver::class.java)
                val skinId = SkinPrefs.skinId.value
                val skin = SkinCatalog.byId(skinId)
                val variant = SkinPrefs.variantOf(skin.id)
                val customArgb = SkinPrefs.customColors.value[skin.id]
                val rawArt = "raw_${skin.id}" in SkinPrefs.flags.value
                val (_, h) = previewSizePx(context)
                val sig = "v2:${skin.id}:$variant:${customArgb ?: 0}:$rawArt:${h.toInt()}"
                val prefs = context.getSharedPreferences("widget_preview_meta", Context.MODE_PRIVATE)
                val lastSig = prefs.getString("last_preview_sig", null)
                val hasGenerated = mgr.getInstalledProvidersForPackage(context.packageName, null)
                    .firstOrNull { it.provider == provider }
                    ?.let { (it.generatedPreviewCategories and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0 }
                    ?: false
                if (!hasGenerated || sig != lastSig || (force && sig != lastSig)) {
                    val ok = mgr.setWidgetPreview(
                        provider,
                        android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                        rv ?: buildPreviewRemoteViews(context),
                    )
                    if (ok) prefs.edit().putString("last_preview_sig", sig).apply()
                }
            }
        }
    }
}

/** Bumped when the widget's time-dependent content should redraw (Glance only re-renders on state changes). */
object WidgetClock {
    val tick = kotlinx.coroutines.flow.MutableStateFlow(0L)
}

class RetroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RetroWidget()
}

/**
 * The same player, sized for the small outer screen of a flip phone. Samsung only lists a widget on the
 * cover screen when its provider also carries the Flex Window declaration (see the manifest).
 */
class RetroCoverWidget : RetroWidget()

class RetroCoverWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RetroCoverWidget()
}

/** Redraws every placed widget: the home-screen one and the cover-screen one. */
suspend fun updateAllRetroWidgets(context: Context) {
    runCatching { RetroWidget().updateAll(context) }
    runCatching { RetroCoverWidget().updateAll(context) }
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
