package com.vyra.browser.ui

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vyra.browser.ui.theme.Card
import com.vyra.browser.ui.theme.Cyan
import com.vyra.browser.ui.theme.Muted
import com.vyra.browser.ui.theme.TextMain

private data class DownItem(val id: Long, val title: String, val size: String, val status: String)

@Composable
fun DownloadsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current

    val items = remember {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterByStatus(
            DownloadManager.STATUS_SUCCESSFUL or DownloadManager.STATUS_RUNNING or DownloadManager.STATUS_PENDING
        )
        runCatching {
            dm.query(query)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val titleCol = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                val sizeCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val list = mutableListOf<DownItem>()
                while (cursor.moveToNext()) {
                    val size = cursor.getLong(sizeCol)
                    val status = when (cursor.getInt(statusCol)) {
                        DownloadManager.STATUS_SUCCESSFUL -> "Done"
                        DownloadManager.STATUS_RUNNING -> "Downloading"
                        else -> "Queued"
                    }
                    list.add(
                        DownItem(
                            id = cursor.getLong(idCol),
                            title = cursor.getString(titleCol) ?: "File",
                            size = if (size > 0) "%.1f MB".format(size / (1024f * 1024f)) else "—",
                            status = status
                        )
                    )
                }
                list.sortedByDescending { it.id }
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Card,
        title = { Text("Downloads", color = TextMain, fontSize = 15.sp) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Cyan) } },
        text = {
            if (items.isEmpty()) {
                Column {
                    Text("No downloads yet", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Files you download in the browser appear here.", color = Muted, fontSize = 11.sp)
                }
            } else {
                LazyColumn(Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items, key = { it.id }) { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(com.vyra.browser.ui.theme.Surface)
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW)
                                                .setDataAndType(
                                                    Uri.parse("content://downloads/all_downloads/${item.id}"),
                                                    "application/octet-stream"
                                                )
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        )
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = TextMain, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.size} · ${item.status}", color = Muted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    )
}
