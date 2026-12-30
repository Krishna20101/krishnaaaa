package com.krishna.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.assistant.ai.AdaptionProvider
import com.krishna.assistant.data.EngineId
import com.krishna.assistant.security.KeyVault
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgCard
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.Success
import com.krishna.assistant.ui.theme.TextPrimary
import com.krishna.assistant.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val keyLabels = mapOf(
    KeyVault.ADAPTION to "Adaption Labs (1250 free credits ⭐)",
    KeyVault.GEMINI to "Gemini (free)",
    KeyVault.MERCURY to "Mercury (Inception)",
    KeyVault.GROQ to "Groq (fastest)",
    KeyVault.OPENAI to "OpenAI"
)

@Composable
fun SettingsScreen(
    engineId: EngineId,
    ratePercent: Int,
    status: String,
    keys: Map<String, String>,
    adaptionModel: String,
    alwaysListening: Boolean,
    autoSend: Boolean,
    bubbleOn: Boolean,
    piperStatus: String,
    onEngineChange: (EngineId) -> Unit,
    onRateChange: (Int) -> Unit,
    onSaveKey: (String, String) -> Unit,
    onAdaptionModelChange: (String) -> Unit,
    onToggleAlwaysListening: () -> Unit,
    onToggleAutoSend: () -> Unit,
    onToggleBubble: () -> Unit,
    onRetryPiper: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onTestVoice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var keyInputs by remember {
        mutableStateOf(KeyVault.ALL.associateWith { "" })
    }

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
        Text(text = "Awaaz, dimaag aur keys — sab yahan.", color = TextSecondary, fontSize = 12.sp)

        Spacer(Modifier.height(22.dp))

        // ---------- AI KEYS ----------
        GlassCard {
            SectionLabel("AI BRAIN KEYS")
            Text(
                text = "Keys phone me encrypted save hoti hain (Android Keystore). APK me kabhi nahi jaati.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(12.dp))

            KeyVault.ALL.forEach { keyName ->
                val saved = keys[keyName].orEmpty()
                Text(
                    text = keyLabels[keyName] ?: keyName,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = keyInputs[keyName].orEmpty(),
                        onValueChange = { v -> keyInputs = keyInputs + (keyName to v) },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = if (saved.isBlank()) "paste key here" else saved,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Cyan.copy(alpha = 0.6f),
                            unfocusedBorderColor = Cyan.copy(alpha = 0.18f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = Cyan
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveKey(keyName, keyInputs[keyName].orEmpty())
                            keyInputs = keyInputs + (keyName to "")
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan.copy(alpha = 0.16f),
                            contentColor = Cyan
                        )
                    ) {
                        Text("Save", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Text(
                text = "Priority: Adaption → Mercury → Gemini → Groq → OpenAI",
                color = TextSecondary,
                fontSize = 10.sp
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "ADAPTION MODEL",
                color = Cyan,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            AdaptionProvider.MODELS.forEach { model ->
                val selected = model == adaptionModel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Cyan.copy(alpha = 0.10f) else Color.Transparent)
                        .clickable { onAdaptionModelChange(model) }
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onAdaptionModelChange(model) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Cyan,
                            unselectedColor = TextSecondary
                        )
                    )
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(text = model, color = TextPrimary, fontSize = 12.sp)
                        Text(
                            text = AdaptionProvider.describe(model),
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Text(
                text = "Free plan: 25 requests/minute. Credits bahut sasta: glm-5.3-flash par ~0.15 credit / 1M input tokens.",
                color = TextSecondary,
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        // ---------- ALWAYS LISTENING ----------
        GlassCard {
            SectionLabel("WAKE WORD (BETA)")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "\"Krishna\" sunta rahe", color = TextPrimary, fontSize = 14.sp)
                    Text(
                        text = "On rakhne par mic khula rahega, battery thodi zyada lagegi",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = alwaysListening,
                    onCheckedChange = { onToggleAlwaysListening() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Cyan,
                        checkedTrackColor = Cyan.copy(alpha = 0.3f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = BgCard
                    )
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Offline neural wake-word engine (Vosk) Phase 2 me aayega.",
                color = TextSecondary,
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        // ---------- OFFLINE VOICE ----------
        GlassCard {
            SectionLabel("OFFLINE VOICE (PIPER)")
            Text(
                text = "25 MB model downloads once, then works without internet forever.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = piperStatus.ifBlank { "Not downloaded yet" },
                color = if (piperStatus.startsWith("Failed")) Color(0xFFFF6B6B) else Cyan,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetryPiper,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Cyan.copy(alpha = 0.16f),
                        contentColor = Cyan
                    )
                ) {
                    Text("Download / Retry", fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- FLOATING BUBBLE ----------
        GlassCard {
            SectionLabel("FLOATING BUBBLE")
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Status bubble on screen", color = TextPrimary, fontSize = 14.sp)
                    Text(
                        "Cyan = idle · Green = listening · Violet = thinking · Orange = speaking",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = bubbleOn,
                    onCheckedChange = { onToggleBubble() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Cyan,
                        checkedTrackColor = Cyan.copy(alpha = 0.3f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = BgCard
                    )
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- WHATSAPP ----------
        GlassCard {
            SectionLabel("WHATSAPP AUTO-SEND")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Send button khud dabaye", color = TextPrimary, fontSize = 14.sp)
                    Text(
                        text = "Off rahe to message likha hua khulega, send aap dabao — zyada safe",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = autoSend,
                    onCheckedChange = { onToggleAutoSend() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Cyan,
                        checkedTrackColor = Cyan.copy(alpha = 0.3f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = BgCard
                    )
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- VOICE ENGINE ----------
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

        Spacer(Modifier.height(14.dp))

        // ---------- SPEED ----------
        GlassCard {
            SectionLabel("SPEED")
            Text(
                text = when {
                    ratePercent == 0 -> "Normal (0%)"
                    ratePercent > 0 -> "+$ratePercent% tez"
                    else -> "$ratePercent% dheema"
                },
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

        Spacer(Modifier.height(14.dp))

        // ---------- VOICE TEST ----------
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
            Spacer(Modifier.height(10.dp))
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
            Spacer(Modifier.height(8.dp))
            Text(text = status, color = TextSecondary, fontSize = 11.sp)
        }

        Spacer(Modifier.height(14.dp))

        // ---------- BACKUP ----------
        GlassCard {
            SectionLabel("BACKUP")
            Text(
                text = "Memory, notes aur reminders ka backup — share karke save karo.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Cyan.copy(alpha = 0.16f),
                        contentColor = Cyan
                    )
                ) {
                    Text("Export", fontSize = 12.sp)
                }
                Button(
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Cyan.copy(alpha = 0.08f),
                        contentColor = Cyan
                    )
                ) {
                    Text("Restore", fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- ABOUT ----------
        GlassCard {
            SectionLabel("ABOUT")
            InfoLine("App", "Krishna")
            InfoLine("Version", com.krishna.assistant.BuildConfig.VERSION_NAME)
            InfoLine("Phase", "1 · voice + brain")
            InfoLine("Build", "GitHub Actions")
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BgCard.copy(alpha = 0.85f))
            .border(1.dp, Cyan.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        content = content
    )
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
        } else if (selected) {
            Text(text = "active", color = Success, fontSize = 9.sp)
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
