package com.krishna.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.assistant.ai.ChatMessage
import com.krishna.assistant.ui.theme.Bg
import com.krishna.assistant.ui.theme.BgCard
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.TextPrimary
import com.krishna.assistant.ui.theme.TextSecondary
import com.krishna.assistant.ui.theme.Violet

/**
 * Chat Command Center — bolna na ho to yahan se SAB kaam:
 * type karo, chip dabao, ya Commands list se choose karo.
 */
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
    var showCommands by remember { mutableStateOf(false) }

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
                .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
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
                Spacer(Modifier.width(6.dp))
            }
            IconButton(onClick = { showCommands = true }) {
                Icon(Icons.Rounded.List, contentDescription = "Commands", tint = Cyan)
            }
        }

        // Quick chips — tap karte hi kaam
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CommandCatalog.quickChips) { chip ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BgCard)
                        .border(1.dp, Cyan.copy(alpha = 0.20f), RoundedCornerShape(50))
                        .clickable { onSend(chip) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(text = chip, color = Cyan, fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.size(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && partial.isBlank() && !thinking) {
                item { EmptyChatHint(onPick = onSend) }
            }

            items(messages) { message ->
                MessageBubble(message)
            }

            if (partial.isNotBlank()) {
                item { MessageBubble(ChatMessage("user", "$partial …"), isLive = true) }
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
                placeholder = { Text("Type karo… (bolna zaroori nahi)", color = TextSecondary, fontSize = 13.sp) },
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

    if (showCommands) {
        CommandsDialog(
            onDismiss = { showCommands = false },
            onPick = { command ->
                showCommands = false
                onSend(command)
            }
        )
    }
}

@Composable
private fun CommandsDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Band karo", color = Cyan)
            }
        },
        title = {
            Column {
                Text("COMMANDS", color = Cyan, fontSize = 14.sp, letterSpacing = 3.sp)
                Text(
                    "Tap karo — bas ho jayega. Bolna zaroori nahi.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                CommandCatalog.groups.forEach { group ->
                    item {
                        Text(
                            text = group.title.uppercase(),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                        )
                    }
                    items(group.items) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPick(pair.second) }
                                .padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = pair.first, color = TextPrimary, fontSize = 13.sp)
                            Text(
                                text = "›",
                                color = Cyan,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    )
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
                .background(if (isUser) Cyan.copy(alpha = 0.12f) else BgCard)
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
private fun EmptyChatHint(onPick: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "💬", fontSize = 30.sp)
        Spacer(Modifier.size(10.dp))
        Text(
            text = "Bolna na ho to type karo — sab kaam hoga.",
            color = TextPrimary,
            fontSize = 14.sp
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = "Neeche koi bhi try karo 👇",
            color = TextSecondary,
            fontSize = 11.sp
        )
        Spacer(Modifier.size(14.dp))

        listOf(
            "youtube khol",
            "briefing do",
            "torch on",
            "notes dikhao"
        ).forEach { command ->
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Cyan.copy(alpha = 0.08f))
                    .border(1.dp, Cyan.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .clickable { onPick(command) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(text = command, color = Cyan, fontSize = 12.sp)
            }
        }
    }
}
