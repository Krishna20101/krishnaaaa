package com.krishna.assistant.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Notification padhne wali service — user Settings → Notification access se ON karta hai.
 * Sirf kaam ke apps track karte hain, sab kuch nahi.
 */
class KrishnaNotificationService : NotificationListenerService() {

    data class Note(
        val app: String,
        val title: String,
        val text: String,
        val time: Long
    )

    override fun onListenerConnected() {
        instance = this
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == applicationContext.packageName) return
        if (pkg !in TRACKED) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        if (extras.getBoolean(Notification.EXTRA_IS_GROUP_SUMMARY, false)) return

        val appName = friendlyName(pkg)
        synchronized(recent) {
            recent.addFirst(Note(appName, title, text, System.currentTimeMillis()))
            while (recent.size > 40) recent.removeLast()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun friendlyName(pkg: String): String = when (pkg) {
        "com.whatsapp" -> "WhatsApp"
        "com.whatsapp.w4b" -> "WhatsApp Business"
        "org.telegram.messenger" -> "Telegram"
        "com.instagram.android" -> "Instagram"
        "com.google.android.apps.messaging" -> "SMS"
        "com.android.dialer", "com.google.android.dialer" -> "Phone"
        "com.google.android.gm" -> "Gmail"
        else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }

    companion object {
        @Volatile
        var instance: KrishnaNotificationService? = null
            private set

        val isRunning: Boolean get() = instance != null

        val recent: ArrayDeque<Note> = ArrayDeque()

        private val TRACKED = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "com.instagram.android",
            "com.google.android.apps.messaging",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.google.android.gm"
        )

        fun snapshot(): List<Note> = synchronized(recent) { recent.toList() }
    }
}
