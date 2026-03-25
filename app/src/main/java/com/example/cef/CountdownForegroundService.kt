package com.example.cef

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.util.concurrent.TimeUnit

class CountdownForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var eventTitle: String = ""
    private var eventTimeMillis: Long = 0L

    private val updater = object : Runnable {
        override fun run() {
            if (eventTimeMillis <= System.currentTimeMillis()) {
                stopSelf()
                return
            }
            val notification = buildNotification(eventTitle, eventTimeMillis)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                eventTitle = intent?.getStringExtra(EXTRA_EVENT_TITLE).orEmpty()
                eventTimeMillis = intent?.getLongExtra(EXTRA_EVENT_TIME_MILLIS, 0L) ?: 0L

                if (eventTitle.isBlank() || eventTimeMillis <= System.currentTimeMillis()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForeground(NOTIFICATION_ID, buildNotification(eventTitle, eventTimeMillis))
                handler.removeCallbacks(updater)
                handler.post(updater)
                return START_STICKY
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(updater)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(title: String, targetTimeMillis: Long) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("Next event: $title")
        .setContentText("Starts in ${remainingText(targetTimeMillis)}")
        .setOnlyAlertOnce(true)
        .setOngoing(true)
        .build()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Countdown Service",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun remainingText(targetTimeMillis: Long): String {
        val remaining = (targetTimeMillis - System.currentTimeMillis()).coerceAtLeast(0)
        val days = TimeUnit.MILLISECONDS.toDays(remaining)
        val hours = TimeUnit.MILLISECONDS.toHours(remaining) % 24
        val minutes = TimeUnit.MILLISECONDS.toMinutes(remaining) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(remaining) % 60
        return "%dd %02dh %02dm %02ds".format(days, hours, minutes, seconds)
    }

    companion object {
        private const val CHANNEL_ID = "countdown_channel"
        private const val NOTIFICATION_ID = 101
        private const val ACTION_START = "com.example.cef.action.START_COUNTDOWN"
        private const val ACTION_STOP = "com.example.cef.action.STOP_COUNTDOWN"
        private const val EXTRA_EVENT_TITLE = "extra_event_title"
        private const val EXTRA_EVENT_TIME_MILLIS = "extra_event_time_millis"

        fun start(context: Context, title: String, startAtMillis: Long) {
            val intent = Intent(context, CountdownForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_EVENT_TITLE, title)
                putExtra(EXTRA_EVENT_TIME_MILLIS, startAtMillis)
            }
            try {
                context.startForegroundService(intent)
            } catch (_: Exception) {
                // Ignore start failures when notification permission is missing.
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, CountdownForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}

