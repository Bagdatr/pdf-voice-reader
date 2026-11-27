package com.pdfvoicereader.app.speech

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel

class PlaybackService : MediaSessionService() {
    private lateinit var engine: SpeechEngine
    private lateinit var player: TtsPlayer
    private lateinit var session: MediaSession
    private lateinit var focus: AudioFocusHelper
    private lateinit var wakeLock: PowerManager.WakeLock
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var stopJob: Job? = null
    private var resumeAfterFocus = false

    override fun onCreate() {
        super.onCreate()
        engine = ReaderHolder.engine(this)
        player = TtsPlayer(mainLooper, engine) { ReaderHolder.title }
        session = MediaSession.Builder(this, player).build()
        wakeLock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pdfvoicereader:playback")
        focus = AudioFocusHelper(this, {
            resumeAfterFocus = focus.wasTransientLoss
            engine.pause()
        }, { if (resumeAfterFocus) { resumeAfterFocus = false; engine.play() } })
        scope.launch {
            engine.state.collectLatest { state ->
                player.refresh()
                if (state.playing) {
                    stopJob?.cancel()
                    if (!wakeLock.isHeld) wakeLock.acquire(4 * 60 * 60 * 1000L)
                    focus.request()
                    resumeAfterFocus = false
                } else {
                    if (wakeLock.isHeld) wakeLock.release()
                    // Keep focus while waiting to resume after a short interruption.
                    if (!resumeAfterFocus) focus.abandon()
                    stopJob?.cancel()
                    stopJob = launch { delay(10 * 60 * 1000L); stopSelf() }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Show a notification at once so Android never kills the app for a late startForeground.
        ServiceCompat.startForeground(this, NOTIFICATION_ID, startNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        return super.onStartCommand(intent, flags, startId)
    }

    private fun startNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Reading", NotificationManager.IMPORTANCE_LOW))
        val open = packageManager.getLaunchIntentForPackage(packageName)
        val pending = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(ReaderHolder.title)
            .setContentText("Reading aloud")
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        focus.abandon()
        session.release()
        if (wakeLock.isHeld) wakeLock.release()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "reading_playback"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
        }
    }
}
