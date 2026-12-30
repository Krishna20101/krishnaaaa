package com.krishna.assistant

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
        setContent {
            KrishnaTheme {
                KrishnaRoot()
            }
        }
    }
}
