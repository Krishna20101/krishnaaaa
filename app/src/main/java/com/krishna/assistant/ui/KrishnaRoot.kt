package com.krishna.assistant.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Chat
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krishna.assistant.KrishnaApp
import com.krishna.assistant.KrishnaViewModel
import com.krishna.assistant.backup.BackupManager
import com.krishna.assistant.permission.PermissionHelper
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgElevated
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.TextSecondary

@Composable
fun KrishnaRoot(vm: KrishnaViewModel = viewModel()) {
    val context = LocalContext.current

    val messages by vm.messages.collectAsState()
    val status by vm.status.collectAsState()
    val listening by vm.listening.collectAsState()
    val speaking by vm.speaking.collectAsState()
    val thinking by vm.thinking.collectAsState()
    val partial by vm.partial.collectAsState()
    val provider by vm.provider.collectAsState()
    val engine by vm.engine.collectAsState()
    val rate by vm.rate.collectAsState()
    val keys by vm.keys.collectAsState()
    val alwaysListening by vm.alwaysListening.collectAsState()
    val audit by vm.audit.collectAsState()
    val autoSend by vm.autoSend.collectAsState()
    val bubbleOn by vm.bubbleOn.collectAsState()
    val piperStatus by vm.piperStatus.collectAsState()
    val adaptionModel by vm.adaptionModel.collectAsState()

    var tab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Settings se wapas aane par permission status refresh ho jaye
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val setupState = remember(refreshTick, tab) {
        SetupState(
            mic = PermissionHelper.hasMic(context),
            contacts = PermissionHelper.hasContacts(context),
            notifications = PermissionHelper.hasNotifications(context),
            accessibility = PermissionHelper.isAccessibilityOn(context),
            notificationAccess = PermissionHelper.isNotificationAccessOn(context),
            writeSettings = PermissionHelper.canWriteSettings(context),
            battery = PermissionHelper.isBatteryUnrestricted(context)
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            Toast.makeText(context, "Mic permission ke bina voice kaam nahi karegi", Toast.LENGTH_LONG)
                .show()
        }
        pendingMicAction = null
        refreshTick++
    }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    fun withMic(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            action()
        } else {
            pendingMicAction = action
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val ok = try {
                val json = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                BackupManager.import(context, json)
            } catch (t: Throwable) {
                false
            }
            Toast.makeText(
                context,
                if (ok) "Backup restore ho gaya" else "Backup file padh nahi paya",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Share kiya text → padh ke sunao · widget "Talk" → mic on
    LaunchedEffect(Unit) {
        KrishnaApp.pendingText?.let { text ->
            KrishnaApp.pendingText = null
            vm.readAloud(text)
        }
        if (KrishnaApp.pendingListen) {
            KrishnaApp.pendingListen = false
            withMic { vm.startListening() }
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
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.Chat, contentDescription = "Chat") },
                    label = { Text("Chat") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2; refreshTick++ },
                    icon = { Icon(Icons.Rounded.Build, contentDescription = "Setup") },
                    label = { Text("Setup") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    colors = navColors()
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (tab) {
                0 -> HomeScreen(
                    status = status,
                    speaking = speaking,
                    listening = listening,
                    engineTitle = "${engine.title}${if (engine.online) " · online" else " · offline"}",
                    onMicTap = {
                        withMic {
                            if (listening) vm.stopListening() else vm.startListening()
                        }
                    },
                    onQuickAction = { command -> vm.submit(command) }
                )

                1 -> ChatScreen(
                    messages = messages,
                    partial = partial,
                    thinking = thinking,
                    listening = listening,
                    status = status,
                    providerLabel = provider,
                    onSend = { vm.submit(it) },
                    onMic = { withMic { vm.startListening() } },
                    onStop = { vm.stopListening() }
                )

                2 -> SetupScreen(
                    state = setupState,
                    audit = audit,
                    onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onRequestContacts = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    onRequestNotifications = {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onOpenAccessibility = { PermissionHelper.openAccessibilitySettings(context) },
                    onOpenNotificationAccess = {
                        PermissionHelper.openNotificationAccessSettings(context)
                    },
                    onOpenWriteSettings = { PermissionHelper.openWriteSettings(context) },
                    onOpenBattery = { PermissionHelper.openBatterySettings(context) }
                )

                else -> SettingsScreen(
                    engineId = engine,
                    ratePercent = rate,
                    status = status,
                    keys = keys,
                    adaptionModel = adaptionModel,
                    alwaysListening = alwaysListening,
                    autoSend = autoSend,
                    bubbleOn = bubbleOn,
                    piperStatus = piperStatus,
                    onEngineChange = { vm.setEngine(it) },
                    onRateChange = { vm.setRate(it) },
                    onSaveKey = { name, value -> vm.saveKey(name, value) },
                    onAdaptionModelChange = { vm.setAdaptionModel(it) },
                    onToggleAlwaysListening = {
                        if (!alwaysListening) withMic { vm.toggleAlwaysListening() }
                        else vm.toggleAlwaysListening()
                    },
                    onToggleAutoSend = { vm.toggleAutoSend() },
                    onRetryPiper = { vm.retryPiperDownload() },
                    onToggleBubble = {
                        if (com.krishna.assistant.service.KrishnaBubbleService.canDraw(context)) {
                            vm.toggleBubble()
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        android.net.Uri.parse("package:" + context.packageName)
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                            Toast.makeText(context, "Allow 'Display over other apps', then toggle again", Toast.LENGTH_LONG).show()
                        }
                    },
                    onExportBackup = {
                        val json = BackupManager.export(context)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Krishna backup")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(
                            Intent.createChooser(send, "Backup save karo").addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK
                            )
                        )
                    },
                    onImportBackup = {
                        backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onTestVoice = { vm.speak(it) }
                )
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Cyan,
    selectedTextColor = Cyan,
    indicatorColor = Cyan.copy(alpha = 0.12f),
    unselectedIconColor = TextSecondary,
    unselectedTextColor = TextSecondary
)
