package com.bookreader.app.presentation.tts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.bookreader.app.R
import com.bookreader.app.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Keeps the narration alive while the user browses the phone and exposes
 * play / pause / stop controls in the notification shade.
 *
 * The speech itself is driven by [TtsManager]; this service only surfaces the
 * transport controls.
 */
@AndroidEntryPoint
class TtsForegroundService : Service() {

    @Inject
    lateinit var ttsManager: TtsManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                ttsManager.pause()
                notifyPlayback()
                return START_STICKY
            }
            ACTION_STOP -> {
                ttsManager.stop()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startForeground(NOTIFICATION_ID, buildNotification(showPause = true))
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun notifyPlayback() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(showPause = false))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Book narration",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Controls for the book that is being read aloud"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(showPause: Boolean): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val pauseIntent = servicePendingIntent(ACTION_PAUSE, 1)
        val stopIntent = servicePendingIntent(ACTION_STOP, 2)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(if (showPause) "Reading aloud…" else "Narration paused")
            .setContentIntent(contentIntent)
            .setOngoing(showPause)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (showPause) R.drawable.ic_pause else R.drawable.ic_play,
                if (showPause) "Pause" else "Resume",
                pauseIntent,
            )
            .addAction(R.drawable.ic_stop, "Stop", stopIntent)
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, TtsForegroundService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val CHANNEL_ID = "golpo_bol_narration"
        private const val NOTIFICATION_ID = 4711

        const val ACTION_START = "com.bookreader.app.action.START_NARRATION"
        const val ACTION_PAUSE = "com.bookreader.app.action.PAUSE_NARRATION"
        const val ACTION_RESUME = "com.bookreader.app.action.RESUME_NARRATION"
        const val ACTION_STOP = "com.bookreader.app.action.STOP_NARRATION"

        fun start(context: Context) {
            val intent = Intent(context, TtsForegroundService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TtsForegroundService::class.java))
        }
    }
}
