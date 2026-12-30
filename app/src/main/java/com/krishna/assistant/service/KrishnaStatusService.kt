package com.krishna.assistant.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.krishna.assistant.MainActivity
import com.krishna.assistant.R
import com.krishna.assistant.reminders.Notifications

/**
 * Persistent "Krishna active" service.
 * Process ko zinda rakhta hai (ColorOS background kill se bachne me help).
 */
class KrishnaStatusService : Service() {

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        try {
            startForeground(NOTIFICATION_ID, buildNotification())
        } catch (t: Throwable) {
            // notification permission nahi mili to service band kar do
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, Notifications.CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Krishna active hai")
            .setContentText("\"Krishna\" bolo ya app kholo")
            .setOngoing(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, KrishnaStatusService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (t: Throwable) {
                // ignore — app chalta rahega
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, KrishnaStatusService::class.java))
            } catch (t: Throwable) {
                // ignore
            }
        }
    }
}
