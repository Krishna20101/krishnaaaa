package com.vyra.browser.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.vyra.browser.browser.Prefs
import com.vyra.browser.ui.theme.Bg
import com.vyra.browser.ui.theme.Card
import com.vyra.browser.ui.theme.Cyan
import com.vyra.browser.ui.theme.Danger
import com.vyra.browser.ui.theme.Muted
import com.vyra.browser.ui.theme.TextMain
import com.vyra.browser.ui.theme.Violet

@Composable
fun FilesScreen() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }

    var rootUri by remember { mutableStateOf(prefs.folderUri) }
    var stack by remember { mutableStateOf(listOf<DocumentFile>()) }
    var version by remember { mutableStateOf(0) }   // refresh trigger

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            prefs.folderUri = uri.toString()
            rootUri = uri.toString()
            stack = emptyList()
            version++
        }
    }

    val currentDir: DocumentFile? = when {
        stack.isNotEmpty() -> stack.last()
        rootUri.isNotBlank() -> DocumentFile.fromTreeUri(context, Uri.parse(rootUri))
        else -> null
    }

    val children = remember(currentDir, version) {
        currentDir?.listFiles()?.sortedWith(
            compareByDescending<DocumentFile> { it.isDirectory }.thenBy { it.name?.lowercase() }
        ) ?: emptyList()
    }

    Column(Modifier.fillMaxSize().background(Bg).padding(16.dp)) {

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (stack.isNotEmpty()) {
                    IconButton(onClick = { stack = stack.dropLast(1); version++ }) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = Cyan)
                    }
                }
                Column {
                    Text("FILES", color = Cyan, fontSize = 18.sp, letterSpacing = 4.sp)
                    Text(
                        currentDir?.name ?: "No folder selected",
                        color = Muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = { picker.launch(null) }) {
                Text(if (rootUri.isBlank()) "Pick folder" else "Change", color = Cyan, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.size(12.dp))

        if (rootUri.isBlank()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Folder, null, tint = Violet, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.size(10.dp))
                    Text("Pick a folder to browse", color = TextMain, fontSize = 14.sp)
                    Text(
                        "Files stay on your phone — nothing is uploaded.",
                        color = Muted,
                        fontSize = 11.sp
                    )
                }
            }
            return@Column
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(children, key = { it.uri.toString() }) { file ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Card)
                        .clickable {
                            if (file.isDirectory) {
                                stack = stack + file
                                version++
                            } else {
                                openFile(context, file)
                            }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                        null,
                        tint = if (file.isDirectory) Cyan else Violet
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            file.name ?: "Unknown",
                            color = TextMain,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (file.isDirectory) "Folder" else humanSize(file.length()),
                            color = Muted,
                            fontSize = 10.sp
                        )
                    }
                    IconButton(onClick = {
                        runCatching { file.delete() }
                        version++
                    }) {
                        Icon(Icons.Rounded.Delete, "Delete", tint = Danger.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

private fun openFile(context: android.content.Context, file: DocumentFile) {
    val mime = file.type ?: "*/*"
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(file.uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun humanSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024f * 1024f))
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024f)
    else -> "$bytes B"
}
