package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Track

interface PlaybackControlListener {
    fun onRemotePlayPause()
    fun onRemoteNext()
    fun onRemotePrevious()
    fun onRemoteSeekTo(positionMs: Long)
    fun onRemoteStop()
}

/**
 * Foreground MediaPlayback service publishing native MediaSession metadata,
 * lockscreen transport controls, notification shade controls, and headset unplug handling.
 */
class VesperPlaybackService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): VesperPlaybackService = this@VesperPlaybackService
    }

    private val binder = LocalBinder()
    private var mediaSession: MediaSession? = null
    private var notificationManager: NotificationManager? = null
    private var listener: PlaybackControlListener? = null
    private var isForeground = false
    private var noisyReceiverRegistered = false

    private var lastTrack: Track? = null
    private var lastArtwork: Bitmap? = null
    private var lastIsPlaying: Boolean = false
    private var lastPositionMs: Long = 0L
    private var lastDurationMs: Long = 0L
    private var lastSpeed: Float = 1.0f

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (lastIsPlaying) {
                    listener?.onRemotePlayPause()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
        initMediaSession()
        registerNoisyReceiver()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> listener?.onRemotePlayPause()
            ACTION_NEXT -> listener?.onRemoteNext()
            ACTION_PREV -> listener?.onRemotePrevious()
            ACTION_STOP -> {
                listener?.onRemoteStop()
                stopForegroundCompat(removeNotification = true)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        unregisterNoisyReceiver()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        stopForegroundCompat(removeNotification = true)
        super.onDestroy()
    }

    fun setControlListener(controlListener: PlaybackControlListener?) {
        this.listener = controlListener
    }

    fun updatePlayback(
        track: Track?,
        artwork: Bitmap?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        playbackSpeed: Float
    ) {
        lastTrack = track
        if (artwork != null) lastArtwork = artwork
        lastIsPlaying = isPlaying
        lastPositionMs = positionMs
        lastDurationMs = durationMs
        lastSpeed = playbackSpeed

        if (track == null) {
            stopForegroundCompat(removeNotification = true)
            return
        }

        updateMediaSession(track, lastArtwork, isPlaying, positionMs, durationMs, playbackSpeed)
        val notification = buildNotification(track, lastArtwork, isPlaying)

        if (isPlaying) {
            runCatching {
                val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
                isForeground = true
            }.onFailure {
                runCatching { notificationManager?.notify(NOTIFICATION_ID, notification) }
            }
        } else {
            if (isForeground) {
                stopForegroundCompat(removeNotification = false)
            }
            runCatching { notificationManager?.notify(NOTIFICATION_ID, notification) }
        }
    }

    private fun initMediaSession() {
        val session = MediaSession(this, "VesperMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (!lastIsPlaying) listener?.onRemotePlayPause()
                }

                override fun onPause() {
                    if (lastIsPlaying) listener?.onRemotePlayPause()
                }

                override fun onSkipToNext() {
                    listener?.onRemoteNext()
                }

                override fun onSkipToPrevious() {
                    listener?.onRemotePrevious()
                }

                override fun onSeekTo(pos: Long) {
                    listener?.onRemoteSeekTo(pos)
                }

                override fun onStop() {
                    listener?.onRemoteStop()
                    stopForegroundCompat(removeNotification = true)
                }
            })
            isActive = true
        }
        mediaSession = session
    }

    private fun updateMediaSession(
        track: Track,
        artwork: Bitmap?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        speed: Float
    ) {
        val session = mediaSession ?: return
        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs.coerceAtLeast(track.durationMs))

        if (artwork != null) {
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, artwork)
        }
        session.setMetadata(metadataBuilder.build())

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        val stateCode = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val state = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, positionMs, if (isPlaying) speed else 0f)
            .build()
        session.setPlaybackState(state)
    }

    private fun buildNotification(
        track: Track,
        artwork: Bitmap?,
        isPlaying: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionPendingIntent(ACTION_PREV, 101)
        val playPausePending = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 102)
        val nextPending = serviceActionPendingIntent(ACTION_NEXT, 103)
        val stopPending = serviceActionPendingIntent(ACTION_STOP, 104)

        val style = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = if (isPlaying) "Pause" else "Play"

        builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(track.title)
            .setContentText(track.artist)
            .setSubText(track.album)
            .setContentIntent(contentPending)
            .setDeleteIntent(stopPending)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setShowWhen(false)
            .setStyle(style)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevPending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    playPauseIcon,
                    playPauseLabel,
                    playPausePending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextPending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Close",
                    stopPending
                ).build()
            )

        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }

        return builder.build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, VesperPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Lockscreen and notification playback controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        if (isForeground) {
            val flags = if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH
            ServiceCompat.stopForeground(this, flags)
            isForeground = false
        } else if (removeNotification) {
            notificationManager?.cancel(NOTIFICATION_ID)
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        runCatching {
            ContextCompat.registerReceiver(
                this,
                becomingNoisyReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { unregisterReceiver(becomingNoisyReceiver) }
        noisyReceiverRegistered = false
    }

    companion object {
        const val CHANNEL_ID = "vesper_playback_channel"
        const val NOTIFICATION_ID = 4201
        const val ACTION_PLAY_PAUSE = "com.example.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.action.NEXT"
        const val ACTION_PREV = "com.example.action.PREV"
        const val ACTION_STOP = "com.example.action.STOP"
    }
}
