package com.krishna.assistant.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.assistant.data.EngineId
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgCard
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.TextPrimary
import com.krishna.assistant.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    engineId: EngineId,
    ratePercent: Int,
    status: String,
    onEngineChange: (EngineId) -> Unit,
    onRateChange: (Int) -> Unit,
    onTestVoice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text(
            text = "SETTINGS",
            color = Cyan,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(text = "Awaaz, speed aur engine — sab yahan.", color = TextSecondary, fontSize = 12.sp)

        Spacer(Modifier.height(24.dp))

        GlassCard {
            SectionLabel("VOICE ENGINE")
            Text(
                text = "Jo tick karoge wahi chalega. Default = Male.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(10.dp))

            EngineId.entries.forEach { option ->
                EngineRow(
                    option = option,
                    selected = option == engineId,
                    onClick = { if (option.ready) onEngineChange(option) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        GlassCard {
            SectionLabel("SPEED")
            Text(
                text = if (ratePercent == 0) "Normal (0%)" else if (ratePercent > 0) "+$ratePercent% tez" else "$ratePercent% dheema",
                color = TextPrimary,
                fontSize = 13.sp
            )
            Slider(
                value = ratePercent.toFloat(),
                onValueChange = { onRateChange(it.roundToInt()) },
                valueRange = -40f..40f,
                steps = 15,
                colors = SliderDefaults.colors(
                    thumbColor = Cyan,
                    activeTrackColor = Cyan,
                    inactiveTrackColor = BgCard
                )
            )
        }

        Spacer(Modifier.height(16.dp))

        GlassCard {
            SectionLabel("VOICE TEST")
            var text by remember {
                mutableStateOf("Namaste Boss, main Krishna hoon. Batao kya karna hai?")
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan.copy(alpha = 0.7f),
                    unfocusedBorderColor = Cyan.copy(alpha = 0.2f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Cyan
                )
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onTestVoice(text) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cyan.copy(alpha = 0.16f),
                    contentColor = Cyan
                )
            ) {
                Text(text = "🔊  Sunao", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            Text(text = status, color = TextSecondary, fontSize = 11.sp)
        }

        Spacer(Modifier.height(16.dp))

        GlassCard {
            SectionLabel("ABOUT")
            InfoLine("App", "Krishna")
            InfoLine("Version", com.krishna.assistant.BuildConfig.VERSION_NAME)
            InfoLine("Phase", "0 · foundation")
            InfoLine("Build", "GitHub Actions")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Keys kabhi app me hardcode nahi hongi — Settings me paste hongi (encrypted).",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun GlassCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BgCard.copy(alpha = 0.85f))
            .border(1.dp, Cyan.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 10.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun EngineRow(option: EngineId, selected: Boolean, onClick: () -> Unit) {
    val alpha = if (option.ready) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Cyan.copy(alpha = 0.08f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) Cyan.copy(alpha = 0.45f) else Cyan.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(enabled = option.ready, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(
                    1.5.dp,
                    if (selected) Cyan else TextSecondary.copy(alpha = 0.5f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Cyan)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.title,
                color = TextPrimary.copy(alpha = alpha),
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = option.subtitle,
                color = TextSecondary.copy(alpha = alpha),
                fontSize = 11.sp
            )
        }
        if (!option.ready) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.linearGradient(listOf(Cyan.copy(alpha = 0.10f), Color.Transparent)))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(text = "soon", color = TextSecondary, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(text = value, color = TextPrimary, fontSize = 12.sp)
    }
}
