package com.retrodeck.app.media

import android.content.Context
import androidx.media3.common.Player

/** Which app the user last played music from, so Play can wake that one up again. */
object LastSource {
    private fun prefs(c: Context) = c.getSharedPreferences("player", Context.MODE_PRIVATE)
    fun get(context: Context): String? = prefs(context).getString("last_source", null)
    fun set(context: Context, pkg: String) {
        if (get(context) != pkg) prefs(context).edit().putString("last_source", pkg).apply()
    }
}

/** The local player's queue, current song and position, kept across restarts. */
object LocalQueue {
    class Saved(val songs: List<Song>, val index: Int, val positionMs: Long)

    private fun prefs(c: Context) = c.getSharedPreferences("local_queue", Context.MODE_PRIVATE)

    fun save(context: Context, player: Player) {
        val n = player.mediaItemCount
        if (n == 0) return
        val ids = (0 until n).mapNotNull { player.getMediaItemAt(it).mediaId.substringAfterLast('/').toLongOrNull() }
        prefs(context).edit()
            .putString("ids", ids.joinToString(","))
            .putInt("index", player.currentMediaItemIndex)
            .putLong("position", player.currentPosition.coerceAtLeast(0))
            .apply()
    }

    /** The saved queue, rebuilt from the phone's library (songs deleted since are skipped). Call off the main thread. */
    fun restore(context: Context): Saved? {
        val p = prefs(context)
        val ids = p.getString("ids", null)?.split(',')?.mapNotNull { it.toLongOrNull() }.orEmpty()
        if (ids.isEmpty()) return null
        val byId = LocalLibrary.load(context).associateBy { it.id }
        val wantIndex = p.getInt("index", 0)
        val songs = ArrayList<Song>()
        var index = 0
        ids.forEachIndexed { i, id ->
            val s = byId[id] ?: return@forEachIndexed
            if (i == wantIndex) index = songs.size
            songs += s
        }
        if (songs.isEmpty()) return null
        val keepPosition = ids.getOrNull(wantIndex)?.let { it in byId } == true
        return Saved(songs, index, if (keepPosition) p.getLong("position", 0) else 0)
    }
}
