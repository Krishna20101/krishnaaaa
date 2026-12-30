package com.krishna.assistant.service

import android.content.Intent
import android.service.quicksettings.TileService
import com.krishna.assistant.MainActivity

/** Notification shade se ek tap me Krishna (Quick Settings tile). */
class KrishnaTileService : TileService() {

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        try {
            startActivityAndCollapse(intent)
        } catch (t: Throwable) {
            try {
                startActivity(intent)
            } catch (ignored: Throwable) {
                // ignore
            }
        }
    }
}
