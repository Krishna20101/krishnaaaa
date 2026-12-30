package com.krishna.assistant.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.assistant.ui.components.KrishnaOrb
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgCard
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.TextPrimary
import com.krishna.assistant.ui.theme.TextSecondary
import com.krishna.assistant.ui.theme.Violet

private data class QuickAction(
    val title: String,
    val icon: ImageVector,
    val command: String
)

private val quickActions = listOf(
    QuickAction("Torch", Icons.Rounded.FlashlightOn, "torch on"),
    QuickAction("Camera", Icons.Rounded.PhotoCamera, "camera khol"),
    QuickAction("Alarm", Icons.Rounded.Alarm, "alarm lagao"),
    QuickAction("Home", Icons.Rounded.Home, "home screen par jao"),
    QuickAction("Alerts", Icons.Rounded.Notifications, "notification kya aaya"),
    QuickAction("Battery", Icons.Rounded.BatteryFull, "battery kitna hai")
)

@Composable
fun HomeScreen(
    status: String,
    speaking: Boolean,
    listening: Boolean,
    engineTitle: String,
    onMicTap: () -> Unit,
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Ambient background animation
    val bgPulse by rememberInfiniteTransition(label = "bg").animateFloat(
        initialValue = 0.30f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(5200), RepeatMode.Reverse),
        label = "bgPulse"
    )

    Box(modifier = modifier.fillMaxSize().background(Bg)) {

        // Glow layers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Cyan.copy(alpha = 0.10f * bgPulse),
                            Color.Transparent
                        ),
                        radius = 900f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Violet.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "KRISHNA",
                color = Cyan,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 10.sp
            )
            Text(
                text = "Tumhara phone. Tumhari awaaz.",
                color = TextSecondary,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(28.dp))

            val orbScale by animateFloatAsState(
                targetValue = if (speaking) 1.06f else 1f,
                animationSpec = tween(400),
                label = "orbScale"
            )

            Box(contentAlignment = Alignment.Center) {
                KrishnaOrb(
                    modifier = Modifier.size(260.dp * orbScale),
                    active = listening || speaking,
                    speaking = speaking
                )
            }

            Spacer(Modifier.height(18.dp))

            StatusChip(text = status, speaking = speaking)

            Spacer(Modifier.height(22.dp))

            MicButton(speaking = speaking, listening = listening, onClick = onMicTap)

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (listening) "sun raha hoon… baat karo" else "bolne ke liye tap karo",
                color = TextSecondary,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(30.dp))

            SectionTitle("QUICK ACTIONS")
            Spacer(Modifier.height(12.dp))

            quickActions.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { action ->
                        QuickCard(
                            action = action,
                            modifier = Modifier.weight(1f),
                            onClick = { onQuickAction(action.command) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(12.dp))

            GlassRow(
                label = "Voice engine",
                value = engineTitle
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusChip(text: String, speaking: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(BgCard.copy(alpha = 0.85f))
            .border(1.dp, Cyan.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val dot by rememberInfiniteTransition(label = "dot").animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "dotAlpha"
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    (if (speaking) Violet else Cyan).copy(alpha = if (speaking) dot else 0.9f)
                )
        )
        Spacer(Modifier.width(9.dp))
        Text(text = text, color = TextPrimary, fontSize = 13.sp)
    }
}

@Composable
private fun MicButton(speaking: Boolean, listening: Boolean, onClick: () -> Unit) {
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "glowAlpha"
    )
    val ringColor = if (speaking) Violet else Cyan

    Box(
        modifier = Modifier
            .size(108.dp)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.22f * glow),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            ringColor.copy(alpha = 0.22f),
                            BgCard
                        )
                    )
                )
                .border(1.5.dp, ringColor.copy(alpha = 0.9f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (listening) "Rok do" else "Bolna shuru karo",
                tint = ringColor,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

@Composable
private fun QuickCard(action: QuickAction, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(BgCard.copy(alpha = 0.9f))
            .border(1.dp, Cyan.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = action.title,
            tint = Cyan,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(text = action.title, color = TextPrimary, fontSize = 12.sp)
    }
}

@Composable
private fun GlassRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BgCard.copy(alpha = 0.7f))
            .border(1.dp, Cyan.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(text = value, color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            color = TextSecondary,
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
