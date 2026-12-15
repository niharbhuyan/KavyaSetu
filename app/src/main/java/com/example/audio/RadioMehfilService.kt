package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.ui.components.AmbientSoundPreset
import com.example.ui.components.AmbientSoundscapePlayer
import com.example.ui.components.AudioReciter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Lock-Screen, Bluetooth & Android Auto compatible Background Audio Service ("Radio Mehfil").
 * Uses a native MediaSession + MediaStyle foreground notification (`foregroundServiceType="mediaPlayback"`).
 */
class RadioMehfilService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaSession: MediaSession? = null
    private var audioReciter: AudioReciter? = null
    private var ambientPlayer: AmbientSoundscapePlayer? = null
    private var loopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        RadioMehfilManager.initialize(this)
        audioReciter = AudioReciter(this)
        ambientPlayer = AmbientSoundscapePlayer()

        mediaSession = MediaSession(this, "KavyaRadioMehfilSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    resumePlayback()
                }

                override fun onPause() {
                    pausePlayback()
                }

                override fun onSkipToNext() {
                    RadioMehfilManager.stepNext()
                    playCurrentTrackLoop()
                }

                override fun onSkipToPrevious() {
                    RadioMehfilManager.stepPrevious()
                    playCurrentTrackLoop()
                }

                override fun onStop() {
                    stopRadioService()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                pausePlayback()
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                RadioMehfilManager.stepNext()
                playCurrentTrackLoop()
                return START_STICKY
            }
            ACTION_PREV -> {
                RadioMehfilManager.stepPrevious()
                playCurrentTrackLoop()
                return START_STICKY
            }
            ACTION_STOP -> {
                stopRadioService()
                return START_NOT_STICKY
            }
            else -> {
                startForegroundWithNotification(isPlaying = true)
                serviceScope.launch(Dispatchers.IO) {
                    val items = runCatching {
                        AppDatabase.getDatabase(this@RadioMehfilService)
                            .shayariDao()
                            .getAllApprovedShayaris()
                            .firstOrNull()
                            ?.map { it.toDomain() }
                    }.getOrNull().orEmpty()
                    RadioMehfilManager.refreshStations(this@RadioMehfilService, items)
                    launch(Dispatchers.Main) {
                        resumePlayback()
                    }
                }
                return START_STICKY
            }
        }
    }

    private fun resumePlayback() {
        RadioMehfilManager.setPlaying(isPlaying = true, lockScreenActive = true)
        if (RadioMehfilManager.state.value.ambientEnabled) {
            ambientPlayer?.setVolume(0.22f)
            ambientPlayer?.play(AmbientSoundPreset.TANPURA)
        }
        playCurrentTrackLoop()
    }

    private fun pausePlayback() {
        loopJob?.cancel()
        audioReciter?.stop()
        ambientPlayer?.stop()
        RadioMehfilManager.setPlaying(isPlaying = false, lockScreenActive = true)
        updateMediaSessionState(isPlaying = false)
        startForegroundWithNotification(isPlaying = false)
    }

    private fun playCurrentTrackLoop() {
        loopJob?.cancel()
        val track = RadioMehfilManager.state.value.currentTrack
        if (track == null) {
            pausePlayback()
            return
        }
        RadioMehfilManager.setPlaying(isPlaying = true, lockScreenActive = true)
        updateMediaSessionMetadata(track.author, track.lines, RadioMehfilManager.state.value.activeStation.title)
        updateMediaSessionState(isPlaying = true)
        startForegroundWithNotification(isPlaying = true)

        audioReciter?.speak(track.lines, track.language)

        // Advance smoothly to the next couplet on the station after recitation finishes
        loopJob = serviceScope.launch {
            delay(3500L)
            while (audioReciter?.isSpeaking?.value == true) {
                delay(700L)
            }
            delay(1800L)
            if (RadioMehfilManager.state.value.isPlaying) {
                RadioMehfilManager.stepNext()
                playCurrentTrackLoop()
            }
        }
    }

    private fun stopRadioService() {
        loopJob?.cancel()
        audioReciter?.stop()
        ambientPlayer?.stop()
        RadioMehfilManager.setPlaying(isPlaying = false, lockScreenActive = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun updateMediaSessionMetadata(author: String, lines: String, stationTitle: String) {
        val meta = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, lines.lines().firstOrNull()?.take(64) ?: "Kavya Setu Verse")
            .putString(MediaMetadata.METADATA_KEY_ARTIST, author)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, stationTitle)
            .build()
        mediaSession?.setMetadata(meta)
    }

    private fun updateMediaSessionState(isPlaying: Boolean) {
        val stateCode = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val pbState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_STOP
            )
            .setState(stateCode, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
            .build()
        mediaSession?.setPlaybackState(pbState)
    }

    private fun startForegroundWithNotification(isPlaying: Boolean) {
        val st = RadioMehfilManager.state.value
        val track = st.currentTrack
        val openAppPending = PendingIntent.getActivity(
            this,
            9101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                track?.id?.let { putExtra("shayari_id", it) }
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = PendingIntent.getService(
            this, 9102,
            Intent(this, RadioMehfilService::class.java).setAction(ACTION_PREV),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val togglePending = PendingIntent.getService(
            this, 9103,
            Intent(this, RadioMehfilService::class.java).setAction(if (isPlaying) ACTION_PAUSE else ACTION_PLAY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nextPending = PendingIntent.getService(
            this, 9104,
            Intent(this, RadioMehfilService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getService(
            this, 9105,
            Intent(this, RadioMehfilService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${st.activeStation.emoji} ${st.activeStation.title}")
            .setContentText(
                track?.let { "${it.author}: ${it.lines.lines().firstOrNull().orEmpty()}" }
                    ?: "Streaming multilingual poetry"
            )
            .setContentIntent(openAppPending)
            .setOngoing(isPlaying)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Prev", prevPending).build())
            .addAction(
                Notification.Action.Builder(
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (isPlaying) "Pause" else "Play",
                    togglePending
                ).build()
            )
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", nextPending).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending).build())

        mediaSession?.sessionToken?.let { token ->
            builder.style = Notification.MediaStyle()
                .setMediaSession(token)
                .setShowActionsInCompactView(0, 1, 2)
        }

        val notification = builder.build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Radio foreground start note: ${e.message}")
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Radio Mehfil Lock-Screen Audio",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Continuous poetry radio controls for lock screen & Bluetooth"
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        loopJob?.cancel()
        audioReciter?.shutdown()
        ambientPlayer?.stop()
        mediaSession?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "RadioMehfilService"
        private const val CHANNEL_ID = "kavya_radio_mehfil_channel"
        private const val NOTIFICATION_ID = 7742
        const val ACTION_PLAY = "com.example.audio.RADIO_PLAY"
        const val ACTION_PAUSE = "com.example.audio.RADIO_PAUSE"
        const val ACTION_NEXT = "com.example.audio.RADIO_NEXT"
        const val ACTION_PREV = "com.example.audio.RADIO_PREV"
        const val ACTION_STOP = "com.example.audio.RADIO_STOP"

        fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, RadioMehfilService::class.java).setAction(action)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && action == ACTION_PLAY) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
