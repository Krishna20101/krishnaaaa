package com.krishna.assistant.data

import android.content.Context

/** Simple on/off switches (secrets nahi — wo KeyVault me hain). */
class AppFlags(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("krishna_flags", Context.MODE_PRIVATE)

    var autoSendWhatsApp: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SEND, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SEND, value).apply()

    var updateCheck: Boolean
        get() = prefs.getBoolean(KEY_UPDATE_CHECK, true)
        set(value) = prefs.edit().putBoolean(KEY_UPDATE_CHECK, value).apply()

    var bubble: Boolean
        get() = prefs.getBoolean(KEY_BUBBLE, false)
        set(value) = prefs.edit().putBoolean(KEY_BUBBLE, value).apply()

    private companion object {
        const val KEY_AUTO_SEND = "auto_send_whatsapp"
        const val KEY_BUBBLE = "floating_bubble"
        const val KEY_UPDATE_CHECK = "update_check"
    }
}
