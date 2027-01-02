package com.vyra.browser.ui

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vyra.browser.browser.AdBlocker
import com.vyra.browser.browser.BrowserViewModel
import com.vyra.browser.browser.Tab
import com.vyra.browser.ui.theme.Card
import com.vyra.browser.ui.theme.Cyan
import com.vyra.browser.ui.theme.Muted
import com.vyra.browser.ui.theme.Surface
import com.vyra.browser.ui.theme.TextMain
import com.vyra.browser.ui.theme.Violet
import java.io.ByteArrayInputStream

private const val DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(vm: BrowserViewModel, onOpenDownloads: () -> Unit) {
    val context = LocalContext.current
    val tabs by vm.tabs.collectAsStateWithLifecycle()
    val activeId by vm.activeId.collectAsStateWithLifecycle()
    val desktop by vm.desktop.collectAsStateWithLifecycle()
    val javaScript by vm.javaScript.collectAsStateWithLifecycle()

    val active: Tab? = tabs.firstOrNull { it.id == activeId }

    var address by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showTabs by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var pageTitle by remember { mutableStateOf("") }

    val defaultUa = remember { WebSettings.getDefaultUserAgent(context) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFF070B12.toInt())
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.setGeolocationEnabled(false)
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
        }
    }

    // --- clients ---
    LaunchedEffect(Unit) {
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                val id = vm.activeId.value
                vm.updateTab(id) { it.copy(progress = newProgress) }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                pageTitle = title.orEmpty()
                val id = vm.activeId.value
                vm.updateTab(id) { it.copy(title = title.orEmpty()) }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: android.webkit.WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString().orEmpty()
                if (vm.prefs.adBlock && url.isNotEmpty() && AdBlocker.shouldBlock(url)) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                return null
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: android.webkit.WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString().orEmpty()
                return handleSpecial(context, url)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                val id = vm.activeId.value
                vm.updateTab(id) {
                    it.copy(url = url ?: it.url, progress = 5)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val id = vm.activeId.value
                vm.updateTab(id) {
                    it.copy(
                        url = url ?: it.url,
                        title = view?.title.orEmpty().ifBlank { it.title },
                        progress = 100,
                        canBack = view?.canGoBack() == true,
                        canForward = view?.canGoForward() == true
                    )
                }
                if (!url.isNullOrBlank()) vm.recordVisit(url, view?.title.orEmpty())
            }
        }

        webView.setDownloadListener(DownloadListener { url, _, contentDisposition, mimeType, _ ->
            runCatching {
                val request = DownloadManager.Request(Uri.parse(url))
                request.setMimeType(mimeType)
                request.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url))
                request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
                )
                (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager)
                    .enqueue(request)
            }
        })
    }

    // --- settings apply ---
    LaunchedEffect(desktop) {
        webView.settings.userAgentString = if (desktop) DESKTOP_UA else defaultUa
        webView.settings.loadWithOverviewMode = !desktop
        webView.reload()
    }
    LaunchedEffect(javaScript) {
        webView.settings.javaScriptEnabled = javaScript
    }

    // --- navigate when active tab changes ---
    LaunchedEffect(active?.id, active?.url) {
        val target = active?.url ?: return@LaunchedEffect
        if (target.isNotBlank() && webView.url != target) {
            webView.loadUrl(target)
        }
    }

    // address bar sync (jab user type nahi kar raha)
    LaunchedEffect(active?.url) {
        if (!editing) address = active?.url.orEmpty()
    }

    BackHandler(enabled = webView.canGoBack()) { webView.goBack() }

    Column(Modifier.fillMaxSize().background(com.vyra.browser.ui.theme.Bg)) {
        // ---------- address bar ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (webView.canGoBack()) webView.goBack() },
                enabled = webView.canGoBack()
            ) {
                Icon(Icons.Rounded.ArrowBack, "Back", tint = if (webView.canGoBack()) TextMain else Muted)
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it; editing = true },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                placeholder = { Text("Search or type URL", color = Muted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Muted) },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan.copy(alpha = 0.6f),
                    unfocusedBorderColor = Cyan.copy(alpha = 0.15f),
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    cursorColor = Cyan,
                    focusedContainerColor = Card,
                    unfocusedContainerColor = Card
                )
            )

            IconButton(onClick = {
                val url = vm.resolveInput(address)
                editing = false
                vm.navigate(url)
            }) {
                Icon(Icons.Rounded.Search, "Go", tint = Cyan)
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, "Menu", tint = TextMain)
                }

                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("New tab") },
                        leadingIcon = { Icon(Icons.Rounded.Add, null) },
                        onClick = { showMenu = false; vm.newTab() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (vm.isBookmarked(active?.url.orEmpty())) "Remove bookmark" else "Add bookmark") },
                        leadingIcon = {
                            Icon(
                                if (vm.isBookmarked(active?.url.orEmpty())) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                null
                            )
                        },
                        onClick = {
                            showMenu = false
                            vm.toggleBookmark(pageTitle.ifBlank { active?.url.orEmpty() }, active?.url.orEmpty())
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Bookmarks") },
                        leadingIcon = { Icon(Icons.Rounded.Star, null) },
                        onClick = { showMenu = false; showBookmarks = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Downloads") },
                        leadingIcon = { Icon(Icons.Rounded.Download, null) },
                        onClick = { showMenu = false; onOpenDownloads() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (desktop) "Mobile site" else "Desktop site") },
                        onClick = { showMenu = false; vm.setDesktop(!desktop) }
                    )
                    DropdownMenuItem(
                        text = { Text("Share page") },
                        onClick = {
                            showMenu = false
                            val url = active?.url.orEmpty()
                            if (url.isNotBlank()) {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, url)
                                        },
                                        "Share"
                                    )
                                )
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (vm.prefs.adBlock) "Ad-block: ON" else "Ad-block: OFF") },
                        onClick = { showMenu = false; vm.setAdBlock(!vm.prefs.adBlock); webView.reload() }
                    )
                }
            }
        }

        // ---------- progress ----------
        val progress = active?.progress ?: 0
        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Cyan,
                trackColor = Surface
            )
        } else {
            Spacer(Modifier.height(2.dp))
        }

        // ---------- webview ----------
        AndroidView(
            factory = { webView },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )

        // ---------- bottom bar: tabs ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = pageTitle.ifBlank { "New tab" },
                color = Muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { showTabs = true }) {
                Text("Tabs (${tabs.size})", color = Cyan, fontSize = 12.sp)
            }
        }
    }

    if (showTabs) {
        ModalBottomSheet(
            onDismissRequest = { showTabs = false },
            containerColor = Card
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tabs", color = TextMain, fontSize = 16.sp)
                    TextButton(onClick = { vm.newTab(); showTabs = false }) {
                        Text("+ New", color = Cyan)
                    }
                }
                LazyColumn {
                    items(tabs, key = { it.id }) { tab ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (tab.id == activeId) Cyan.copy(alpha = 0.10f) else Color.Transparent)
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    tab.title.ifBlank { tab.url },
                                    color = TextMain,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    tab.url,
                                    color = Muted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { vm.selectTab(tab.id); showTabs = false }) {
                                Icon(Icons.Rounded.ArrowForward, "Open", tint = Cyan)
                            }
                            IconButton(onClick = { vm.closeTab(tab.id) }) {
                                Icon(Icons.Rounded.Close, "Close", tint = Muted)
                            }
                        }
                    }
                }
            }
        }
    }

    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    if (showBookmarks) {
        ListDialog(
            title = "Bookmarks",
            items = bookmarks.map { it.first.ifBlank { it.second } to it.second },
            onDismiss = { showBookmarks = false },
            onPick = { url -> showBookmarks = false; vm.newTab(url); }
        )
    }

    val history by vm.history.collectAsStateWithLifecycle()
    if (showHistory) {
        ListDialog(
            title = "History",
            items = history.take(40).map { (it.second.ifBlank { it.third }) to it.third },
            onDismiss = { showHistory = false },
            onPick = { url -> showHistory = false; vm.newTab(url) }
        )
    }
}

@Composable
private fun ListDialog(
    title: String,
    items: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Card,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Cyan) } },
        title = { Text(title, color = TextMain, fontSize = 15.sp) },
        text = {
            if (items.isEmpty()) {
                Text("Nothing here yet", color = Muted, fontSize = 13.sp)
            } else {
                LazyColumn(Modifier.height(360.dp)) {
                    items(items) { (label, url) ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .padding(vertical = 8.dp)
                        ) {
                            Text(label, color = TextMain, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(url, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onPick(url) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                                Text("Open", color = Cyan, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    )
}

/** tel:, mailto:, intent://, market:// — app me kholo. */
private fun handleSpecial(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("about:")) return false

    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (t: Throwable) {
        true
    }
}
