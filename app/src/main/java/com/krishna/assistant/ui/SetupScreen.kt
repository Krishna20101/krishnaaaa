package com.krishna.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgCard
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.Danger
import com.krishna.assistant.ui.theme.Success
import com.krishna.assistant.ui.theme.TextPrimary
import com.krishna.assistant.ui.theme.TextSecondary

data class SetupState(
    val mic: Boolean = false,
    val contacts: Boolean = false,
    val notifications: Boolean = false,
    val accessibility: Boolean = false,
    val notificationAccess: Boolean = false,
    val writeSettings: Boolean = false,
    val battery: Boolean = false
) {
    val readyCount: Int
        get() = listOf(mic, contacts, accessibility, notificationAccess).count { it }

    val total: Int get() = 4
}

@Composable
fun SetupScreen(
    state: SetupState,
    audit: List<String>,
    onRequestMic: () -> Unit,
    onRequestContacts: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenBattery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text(text = "SETUP", color = Cyan, fontSize = 20.sp, letterSpacing = 6.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Krishna ko phone chalane ke liye ye permissions chahiye.",
            color = TextSecondary,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BgCard.copy(alpha = 0.85f))
                .border(1.dp, Cyan.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Zaroori permissions", color = TextPrimary, fontSize = 13.sp)
            Text(
                text = "${state.readyCount} / ${state.total}",
                color = if (state.readyCount == state.total) Success else Cyan,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(14.dp))

        PermissionRow(
            title = "Microphone",
            subtitle = "Bolo to sunne ke liye",
            granted = state.mic,
            actionLabel = "Allow",
            onAction = onRequestMic
        )
        PermissionRow(
            title = "Contacts",
            subtitle = "Naam se call / WhatsApp ke liye",
            granted = state.contacts,
            actionLabel = "Allow",
            onAction = onRequestContacts
        )
        PermissionRow(
            title = "Notifications",
            subtitle = "Krishna ka status dikhane ke liye",
            granted = state.notifications,
            actionLabel = "Allow",
            onAction = onRequestNotifications
        )
        PermissionRow(
            title = "Accessibility (sabse zaroori)",
            subtitle = "Apps kholna, button dabana, screenshot, lock",
            granted = state.accessibility,
            actionLabel = "Kholo",
            onAction = onOpenAccessibility,
            highlight = true
        )
        PermissionRow(
            title = "Notification access",
            subtitle = "WhatsApp / SMS notification padhne ke liye",
            granted = state.notificationAccess,
            actionLabel = "Kholo",
            onAction = onOpenNotificationAccess
        )
        PermissionRow(
            title = "Modify system settings",
            subtitle = "Brightness control ke liye",
            granted = state.writeSettings,
            actionLabel = "Kholo",
            onAction = onOpenWriteSettings
        )
        PermissionRow(
            title = "Battery: no restriction",
            subtitle = "Background me band na ho (OPPO/ColorOS par zaroori)",
            granted = state.battery,
            actionLabel = "Kholo",
            onAction = onOpenBattery
        )

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Cyan.copy(alpha = 0.06f))
                .border(1.dp, Cyan.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "OPPO/Realme tip: Settings → App Management → Auto-start me Krishna ko ON karo, " +
                    "aur Recent Apps me Krishna ko lock karo — warna background me band ho jayega.",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(text = "RECENT ACTIONS", color = TextSecondary, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))

        if (audit.isEmpty()) {
            Text(text = "Abhi koi action nahi chala.", color = TextSecondary, fontSize = 12.sp)
        } else {
            audit.take(12).forEach { line ->
                Text(text = "• $line", color = TextPrimary, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BgCard.copy(alpha = 0.8f))
            .border(
                1.dp,
                if (highlight && !granted) Cyan.copy(alpha = 0.35f) else Cyan.copy(alpha = 0.10f),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (granted) Success else Danger.copy(alpha = 0.8f))
        )
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = TextSecondary, fontSize = 11.sp)
        }

        if (!granted) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cyan.copy(alpha = 0.16f),
                    contentColor = Cyan
                )
            ) {
                Text(text = actionLabel, fontSize = 11.sp)
            }
        } else {
            Text(text = "ON", color = Success, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
