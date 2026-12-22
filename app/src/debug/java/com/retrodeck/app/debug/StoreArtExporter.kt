package com.retrodeck.app.debug

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Bundle
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.skins.SkinCatalog
import com.retrodeck.app.ui.skins.WidgetFrame
import java.io.File
import kotlin.math.sin

/**
 * Debug-only: renders every skin's home-screen widget, in every colorway, to PNG for store art.
 *
 *   adb shell am start -n com.retrodeck.app/.debug.StoreArtExporter --ei scale 3
 *   adb pull /sdcard/Android/data/com.retrodeck.app/files/store-art
 */
class StoreArtExporter : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("pin", false)) {
            // Ask the launcher to add the widget, for checking it on a real home screen.
            val mgr = android.appwidget.AppWidgetManager.getInstance(this)
            mgr.requestPinAppWidget(android.content.ComponentName(this, com.retrodeck.app.widget.RetroWidgetReceiver::class.java), null, null)
            finish()
            return
        }
        val scale = intent.getIntExtra("scale", 3).coerceIn(1, 4)
        val title = intent.getStringExtra("title") ?: "Midnight City"
        val artist = intent.getStringExtra("artist") ?: "M83"
        Thread {
            val out = File(getExternalFilesDir(null), intent.getStringExtra("dir") ?: "store-art").apply { deleteRecursively(); mkdirs() }
            val art = albumArt(600)
            val np = NowPlaying(
                title = title, artist = artist, album = "Hurry Up, We're Dreaming", art = art,
                isPlaying = true, positionMs = 48_000L, durationMs = 243_000L,
            )
            val levels = FloatArray(16) { b -> (0.85f - b * 0.035f + 0.18f * sin(b * 1.7f)).coerceIn(0.12f, 0.95f) }
            val w = 540f * scale
            val h = 540f * scale / intent.getFloatExtra("ar", 1.8f)
            val geoJson = StringBuilder("{")
            // The newspaper prints lyrics. Real lyrics can't go in store art, so it gets an original
            // song written for the listing, with synced lines so one is highlighted as "being sung".
            val paperNp = np.copy(title = "Front Page Love", artist = "The Night Editions", album = "Late Edition")
            val words = listOf(
                "Ink on my fingers, ink on the moon,", "stop the presses, I'm coming home soon.",
                "Every headline whispers your name,", "every column reads the same.",
                "Hold the front page, hold me tight,", "we're the story of the night.",
                "Paper hearts and neon rain,", "print it twice and play again.",
            )
            com.retrodeck.app.media.LyricsRepository.showForPreview(
                com.retrodeck.app.media.LyricsRepository.State(
                    key = com.retrodeck.app.media.LyricsRepository.keyOf(paperNp.title, paperNp.artist),
                    status = com.retrodeck.app.media.LyricsRepository.Status.Found,
                    synced = words.mapIndexed { i, t -> com.retrodeck.app.media.LyricsRepository.Line(40_000L + i * 4_000L, t) },
                )
            )
            for (skin in SkinCatalog.all) {
                runCatching {
                    val g = skin.widgetLayout(w, h)
                    fun r(x: androidx.compose.ui.geometry.Rect) =
                        "[${x.left / w},${x.top / h},${x.right / w},${x.bottom / h}]"
                    if (geoJson.length > 1) geoJson.append(',')
                    geoJson.append("\"${skin.id}\":{\"name\":\"${skin.name}\",\"variants\":[")
                        .append(skin.variants.joinToString(",") { "\"${it.name}\"" })
                        .append("],\"screen\":${r(g.screen)},\"buttons\":[")
                        .append(g.buttons.joinToString(",") { r(it) }).append("]}")
                }
                for (v in skin.variants.indices) {
                    runCatching {
                        // turn=true renders like the "Rotate widget" option: laid out sideways, turned a quarter turn
                        val turn = intent.getBooleanExtra("turn", false) && h > w * 1.2f
                        val lw = if (turn) h else w
                        val lh = if (turn) w else h
                        val geo = skin.widgetLayout(lw, lh)
                        val frame = WidgetFrame(if (skin.id == "dailyspin") paperNp else np, v, art, geo, t = 0.4f, timeMs = 440L, levels = levels, beatIndex = 1, phase = 0.3f)
                        val img = ImageBitmap(w.toInt(), h.toInt())
                        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(lw, lh)) {
                            if (turn) with(com.retrodeck.app.widget.WidgetTurn) { turned(lh) { skin.widget(this, frame) } } else skin.widget(this, frame)
                        }
                        File(out, "widget_${skin.id}_$v.png").outputStream().use {
                            img.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                    }.onFailure { android.util.Log.e("StoreArt", "${skin.id}/$v", it) }
                }
            }
            File(out, "geometry.json").writeText(geoJson.append('}').toString())
            android.util.Log.i("StoreArt", "done -> $out")
            runOnUiThread { finish() }
        }.start()
    }

    /** Stand-in cover: a vinyl-ish target in sunset colors, same look as the store screenshots. */
    private fun albumArt(size: Int): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(size * 0.3f, size * 0.25f, size * 1.1f, 0xFFE0408A.toInt(), 0xFF5B1F8F.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null
        val cx = size / 2f
        p.color = 0xFFF2A93B.toInt(); c.drawCircle(cx, cx, size * 0.36f, p)
        p.color = 0xFFE0408A.toInt(); c.drawCircle(cx, cx, size * 0.24f, p)
        p.color = 0xFF3A1E6E.toInt(); c.drawCircle(cx, cx, size * 0.13f, p)
        p.color = 0xFFF2A93B.toInt(); c.drawCircle(cx, cx, size * 0.035f, p)
        return b
    }
}
