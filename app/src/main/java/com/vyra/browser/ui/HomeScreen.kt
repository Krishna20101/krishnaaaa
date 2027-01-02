package com.vyra.browser.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vyra.browser.ads.BannerAd
import com.vyra.browser.browser.BrowserViewModel
import com.vyra.browser.ui.theme.Bg
import com.vyra.browser.ui.theme.Card
import com.vyra.browser.ui.theme.Cyan
import com.vyra.browser.ui.theme.Muted
import com.vyra.browser.ui.theme.TextMain
import com.vyra.browser.ui.theme.Violet

private val quickLinks = listOf(
    "Google" to "https://www.google.com",
    "YouTube" to "https://m.youtube.com",
    "Facebook" to "https://m.facebook.com",
    "Instagram" to "https://www.instagram.com",
    "X" to "https://x.com",
    "Reddit" to "https://www.reddit.com",
    "Amazon" to "https://www.amazon.in",
    "Flipkart" to "https://www.flipkart.com",
    "Wikipedia" to "https://m.wikipedia.org",
    "ChatGPT" to "https://chatgpt.com",
    "Gemini" to "https://gemini.google.com",
    "GitHub" to "https://github.com"
)

@Composable
fun HomeScreen(vm: BrowserViewModel, onOpen: (String) -> Unit, onOpenDownloads: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("VYRA", color = Cyan, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp)
                    Text("Fast, private browser", color = Muted, fontSize = 11.sp)
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Card)
                        .clickable { onOpenDownloads() }
                        .padding(10.dp)
                ) {
                    Icon(Icons.Rounded.Download, "Downloads", tint = Cyan)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                placeholder = { Text("Search or type a website", color = Muted, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Muted) },
                trailingIcon = {
                    TextButton(onClick = { if (query.isNotBlank()) onOpen(vm.resolveInput(query)) }) {
                        Text("Go", color = Cyan)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan.copy(alpha = 0.6f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Card,
                    unfocusedContainerColor = Card,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    cursorColor = Cyan
                )
            )
        }

        item {
            Text("QUICK LINKS", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickLinks.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (name, url) ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Card)
                                    .clickable { onOpen(url) }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    name,
                                    color = TextMain,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            item { Text("BOOKMARKS", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp) }
            items(bookmarks.take(6)) { (title, url) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Card)
                        .clickable { onOpen(url) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(Violet)
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title.ifBlank { url }, color = TextMain, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(url, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item { Text("RECENT", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp) }
            items(history.take(8)) { (_, title, url) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpen(url) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(title.ifBlank { url }, color = TextMain, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(url, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            BannerAd()
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
