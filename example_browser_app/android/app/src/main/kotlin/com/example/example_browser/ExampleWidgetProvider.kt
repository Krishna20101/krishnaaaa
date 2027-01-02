package com.example.example_browser

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews

class ExampleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.app_widget)

        views.setOnClickPendingIntent(
            R.id.widget_search,
            activityIntent(context, "examplebrowser://open", 1001)
        )
        views.setOnClickPendingIntent(
            R.id.widget_new_tab,
            activityIntent(context, "examplebrowser://open", 1002)
        )
        views.setOnClickPendingIntent(
            R.id.widget_incognito,
            activityIntent(context, "examplebrowser://incognito", 1003)
        )
        views.setOnClickPendingIntent(
            R.id.widget_downloads,
            activityIntent(context, "examplebrowser://downloads", 1004)
        )

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun activityIntent(
        context: Context,
        uri: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
            setPackage(context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
