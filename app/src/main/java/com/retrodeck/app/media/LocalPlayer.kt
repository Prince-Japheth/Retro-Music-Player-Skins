package com.retrodeck.app.media

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

/** Starts songs from the phone's library on RetroDeck's own player ([LocalPlaybackService]). */
object LocalPlayer {
    private var controller: ListenableFuture<MediaController>? = null

    private fun connect(context: Context): ListenableFuture<MediaController> {
        controller?.let { f -> if (!f.isDone || runCatching { f.get().isConnected }.getOrDefault(false)) return f }
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, LocalPlaybackService::class.java))
        return MediaController.Builder(app, token).buildAsync().also { controller = it }
    }

    /** Plays [songs] starting at [index] (the rest of the list follows), optionally shuffled. */
    fun play(context: Context, songs: List<Song>, index: Int, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val f = connect(context)
        f.addListener({
            val c = runCatching { f.get() }.getOrNull() ?: return@addListener
            c.shuffleModeEnabled = shuffle
            c.setMediaItems(songs.map { it.toMediaItem() }, index.coerceIn(0, songs.lastIndex), 0L)
            c.prepare()
            c.play()
        }, ContextCompat.getMainExecutor(context))
    }
}
