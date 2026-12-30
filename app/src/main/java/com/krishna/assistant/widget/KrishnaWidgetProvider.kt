package com.krishna.assistant.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.krishna.assistant.MainActivity
import com.krishna.assistant.R
import com.krishna.assistant.actions.DeviceControls
import com.krishna.assistant.reminders.Notifications

/** Home screen widget: Torch · Briefing · Talk · Open */
class KrishnaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            ACTION_TORCH -> {
                DeviceControls.setTorch(context, !DeviceControls.isTorchOn())
            }

            ACTION_BRIEFING -> {
                val battery = DeviceControls.batteryPercent(context)
                Notifications.showReminder(
                    context,
                    9000,
                    "Boss, battery $battery% hai. App kholo poori briefing ke liye."
                )
            }

            ACTION_TALK, ACTION_OPEN -> {
                openApp(context, startListening = intent.action == ACTION_TALK)
            }
        }
    }

    private fun openApp(context: Context, startListening: Boolean) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (startListening) putExtra(EXTRA_START_LISTENING, true)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_krishna)
        views.setOnClickPendingIntent(R.id.btn_torch, pending(context, ACTION_TORCH, 1))
        views.setOnClickPendingIntent(R.id.btn_briefing, pending(context, ACTION_BRIEFING, 2))
        views.setOnClickPendingIntent(R.id.btn_talk, pending(context, ACTION_TALK, 3))
        views.setOnClickPendingIntent(R.id.btn_open, pending(context, ACTION_OPEN, 4))
        return views
    }

    private fun pending(context: Context, action: String, code: Int): PendingIntent {
        val intent = Intent(context, KrishnaWidgetProvider::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_TORCH = "com.krishna.assistant.widget.TORCH"
        const val ACTION_BRIEFING = "com.krishna.assistant.widget.BRIEFING"
        const val ACTION_TALK = "com.krishna.assistant.widget.TALK"
        const val ACTION_OPEN = "com.krishna.assistant.widget.OPEN"
        const val EXTRA_START_LISTENING = "start_listening"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, KrishnaWidgetProvider::class.java)
            )
            ids.forEach { manager.updateAppWidget(it, RemoteViews(context.packageName, R.layout.widget_krishna)) }
        }
    }
}
