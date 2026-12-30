package com.krishna.assistant

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.krishna.assistant.ui.KrishnaRoot
import com.krishna.assistant.ui.theme.KrishnaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            KrishnaTheme {
                KrishnaRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    /** Kisi bhi app se text share → Krishna padh ke sunayega. */
    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) KrishnaApp.pendingText = shared
        }
        if (intent.getBooleanExtra("start_listening", false)) {
            KrishnaApp.pendingListen = true
        }
    }
}
