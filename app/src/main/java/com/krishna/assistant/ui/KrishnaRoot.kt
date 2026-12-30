package com.krishna.assistant.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.krishna.assistant.data.EngineId
import com.krishna.assistant.data.SettingsStore
import com.krishna.assistant.tts.SpeakCallbacks
import com.krishna.assistant.tts.TtsManager
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgElevated
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun KrishnaRoot() {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context.applicationContext) }
    val engineId by settings.engine.collectAsState(initial = EngineId.EDGE_MALE)
    val rate by settings.ratePercent.collectAsState(initial = 0)
    val tts = remember { TtsManager(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Ready hoon, Boss.") }
    var speaking by remember { mutableStateOf(false) }

    LaunchedEffect(engineId) { tts.engineId = engineId }

    DisposableEffect(Unit) {
        onDispose { tts.release() }
    }

    fun say(text: String) {
        if (text.isBlank()) return
        scope.launch {
            speaking = true
            status = "Bol raha hoon…"
            tts.speak(
                text = text,
                ratePercent = rate,
                cb = SpeakCallbacks(
                    onStart = { speaking = true },
                    onDone = {
                        speaking = false
                        status = "Ready hoon, Boss."
                    },
                    onError = { err ->
                        speaking = false
                        status = err
                    },
                    onInfo = { msg -> status = msg }
                )
            )
        }
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar(containerColor = BgElevated, tonalElevation = 0.dp) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Cyan,
                        selectedTextColor = Cyan,
                        indicatorColor = Cyan.copy(alpha = 0.12f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Cyan,
                        selectedTextColor = Cyan,
                        indicatorColor = Cyan.copy(alpha = 0.12f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (tab) {
                0 -> HomeScreen(
                    status = status,
                    speaking = speaking,
                    engineTitle = "${engineId.title}${if (engineId.online) " · online" else " · offline"}",
                    onMicTap = { say("Haan Boss? Main sun raha hoon, bolo.") },
                    onQuickAction = { name ->
                        Toast.makeText(
                            context,
                            "$name — Phase 2 me active hoga",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                else -> SettingsScreen(
                    engineId = engineId,
                    ratePercent = rate,
                    status = status,
                    onEngineChange = { id ->
                        scope.launch { settings.setEngine(id) }
                        status = "Engine: ${id.title}"
                    },
                    onRateChange = { v -> scope.launch { settings.setRate(v) } },
                    onTestVoice = { text -> say(text) }
                )
            }
        }
    }
}
