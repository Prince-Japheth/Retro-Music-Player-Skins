package com.retrodeck.app.media

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.retrodeck.app.R
import com.retrodeck.app.ui.MainActivity

/**
 * RetroDeck's own music player, for songs stored on the phone. It publishes a standard media session, so the
 * skins, widget, lyrics and visualizers show and control it exactly like Spotify or any other player, and Android
 * gives it lock-screen / notification controls and keeps it playing in the background.
 */
@OptIn(UnstableApi::class)
class LocalPlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelName(R.string.app_name)
                .build()
                .apply { setSmallIcon(R.drawable.ic_notification) },
        )
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val s = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .setCallback(object : MediaSession.Callback {
                // items arrive from the controller without their file URI: restore it from the request metadata / id
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
                    mediaItems.map { item ->
                        val uri = item.requestMetadata.mediaUri ?: Uri.parse(item.mediaId)
                        item.buildUpon().setUri(uri).build()
                    }.toMutableList(),
                )
                // play on the lock screen / headphones after RetroDeck's player was closed: pick up where it left off
                override fun onPlaybackResumption(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                    val result = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
                    // reading the library touches storage: do it off the main thread
                    Thread {
                        val saved = LocalQueue.restore(this@LocalPlaybackService)
                        if (saved == null) result.setException(UnsupportedOperationException("nothing to resume"))
                        else result.set(MediaSession.MediaItemsWithStartPosition(saved.songs.map { it.toMediaItem() }, saved.index, saved.positionMs))
                    }.start()
                    return result
                }
            })
            .build()
        session = s
        // remember the queue so Play can resume it after this service is gone
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = LocalQueue.save(this@LocalPlaybackService, player)
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) LastSource.set(this@LocalPlaybackService, packageName)
                LocalQueue.save(this@LocalPlaybackService, player)
            }
        })
        // Without notification access RetroDeck can't see other apps' sessions, but it can always see its own.
        PlayerRepository.attachOwn(this, s.platformToken)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        // keep playing in the background if music is on; otherwise there's nothing to keep the service for
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.player?.let { LocalQueue.save(this, it) }
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
