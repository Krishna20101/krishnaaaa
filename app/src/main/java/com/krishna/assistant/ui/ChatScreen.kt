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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.assistant.ai.ChatMessage
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgCard
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.TextPrimary
import com.krishna.assistant.ui.theme.TextSecondary
import com.krishna.assistant.ui.theme.Violet

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    partial: String,
    thinking: Boolean,
    listening: Boolean,
    status: String,
    providerLabel: String,
    onSend: (String) -> Unit,
    onMic: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(messages.size, thinking, partial) {
        val last = messages.size + if (thinking || partial.isNotBlank()) 1 else 0
        if (last > 0) listState.animateScrollToItem(last - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Bg)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = "CHAT", color = Cyan, fontSize = 18.sp, letterSpacing = 6.sp)
                Text(text = status, color = TextSecondary, fontSize = 11.sp)
            }
            if (providerLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Violet.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(text = providerLabel, color = Violet, fontSize = 10.sp)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && partial.isBlank() && !thinking) {
                item {
                    EmptyChatHint()
                }
            }

            items(messages) { message ->
                MessageBubble(message)
            }

            if (partial.isNotBlank()) {
                item {
                    MessageBubble(ChatMessage("user", "$partial …"), isLive = true)
                }
            }

            if (thinking) {
                item { ThinkingBubble() }
            }
        }

        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgCard.copy(alpha = 0.9f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type karo…", color = TextSecondary, fontSize = 13.sp) },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan.copy(alpha = 0.6f),
                    unfocusedBorderColor = Cyan.copy(alpha = 0.15f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Cyan
                )
            )

            Spacer(Modifier.width(6.dp))

            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onSend(input)
                        input = ""
                    }
                }
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Bhejo", tint = Cyan)
            }

            IconButton(onClick = { if (listening) onStop() else onMic() }) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    (if (listening) Violet else Cyan).copy(alpha = 0.28f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            1.dp,
                            (if (listening) Violet else Cyan).copy(alpha = 0.8f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "Mic",
                        tint = if (listening) Violet else Cyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, isLive: Boolean = false) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    if (isUser) Cyan.copy(alpha = 0.12f) else BgCard
                )
                .border(
                    1.dp,
                    if (isUser) Cyan.copy(alpha = 0.30f) else Violet.copy(alpha = 0.22f),
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.text,
                color = if (isLive) TextSecondary else TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun ThinkingBubble() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(BgCard)
                .border(1.dp, Violet.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(text = "Soch raha hoon…", color = TextSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun EmptyChatHint() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "🕊", color = Cyan.copy(alpha = 0.5f), fontSize = 34.sp)
        Spacer(Modifier.size(12.dp))
        Text(
            text = "Boss, mic dabao ya type karo.",
            color = TextPrimary,
            fontSize = 15.sp
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = "\"Krishna, aaj ka din kaisa rahega?\"",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.size(18.dp))
        Text(
            text = "AI key Settings me daalni padegi (ek baar)",
            color = TextSecondary.copy(alpha = 0.7f),
            fontSize = 11.sp
        )
    }
}
