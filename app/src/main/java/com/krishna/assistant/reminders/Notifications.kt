package com.krishna.assistant.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.krishna.assistant.MainActivity
import com.krishna.assistant.R

object Notifications {

    const val CHANNEL_REMINDERS = "krishna_reminders"
    const val CHANNEL_STATUS = "krishna_status"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Krishna Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Yaad dilane ke liye" }

        val status = NotificationChannel(
            CHANNEL_STATUS,
            "Krishna Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Krishna ka status" }

        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(status)
    }

    fun showReminder(context: Context, id: Int, message: String) {
        ensureChannels(context)

        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Krishna yaad dila raha hai")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()

        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(id, notification)
        }
    }
}
