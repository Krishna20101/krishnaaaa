package com.vyra.browser.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class Tab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "about:blank",
    val title: String = "",
    val progress: Int = 0,
    val canBack: Boolean = false,
    val canForward: Boolean = false
)

enum class SearchEngine(val key: String, val label: String, val queryUrl: String, val home: String) {
    GOOGLE("google", "Google", "https://www.google.com/search?q=", "https://www.google.com"),
    BING("bing", "Bing", "https://www.bing.com/search?q=", "https://www.bing.com"),
    DUCK("duck", "DuckDuckGo", "https://duckduckgo.com/?q=", "https://duckduckgo.com"),
    BRAVE("brave", "Brave", "https://search.brave.com/search?q=", "https://search.brave.com");

    companion object {
        fun of(key: String): SearchEngine = entries.firstOrNull { it.key == key } ?: GOOGLE
    }
}

class BrowserViewModel(app: Application) : AndroidViewModel(app) {

    val prefs = Prefs(app)

    private val _tabs = MutableStateFlow(
        listOf(Tab(url = prefs.homepage))
    )
    val tabs: StateFlow<List<Tab>> = _tabs.asStateFlow()

    private val _activeId = MutableStateFlow(_tabs.value.first().id)
    val activeId: StateFlow<String> = _activeId.asStateFlow()

    private val _bookmarks = MutableStateFlow(prefs.bookmarks())
    val bookmarks: StateFlow<List<Pair<String, String>>> = _bookmarks.asStateFlow()

    private val _history = MutableStateFlow(prefs.history())
    val history: StateFlow<List<Triple<Long, String, String>>> = _history.asStateFlow()

    private val _adBlock = MutableStateFlow(prefs.adBlock)
    val adBlock: StateFlow<Boolean> = _adBlock.asStateFlow()

    private val _desktop = MutableStateFlow(prefs.desktopMode)
    val desktop: StateFlow<Boolean> = _desktop.asStateFlow()

    private val _js = MutableStateFlow(prefs.javaScript)
    val javaScript: StateFlow<Boolean> = _js.asStateFlow()

    fun activeTab(): Tab? = _tabs.value.firstOrNull { it.id == _activeId.value }

    fun newTab(url: String = prefs.homepage, select: Boolean = true) {
        val tab = Tab(url = url)
        _tabs.value = _tabs.value + tab
        if (select) _activeId.value = tab.id
    }

    fun closeTab(id: String) {
        val remaining = _tabs.value.filterNot { it.id == id }
        if (remaining.isEmpty()) {
            newTab()
            return
        }
        _tabs.value = remaining
        if (_activeId.value == id) _activeId.value = remaining.last().id
    }

    fun selectTab(id: String) {
        _activeId.value = id
    }

    fun updateTab(id: String, block: (Tab) -> Tab) {
        _tabs.value = _tabs.value.map { if (it.id == id) block(it) else it }
    }

    fun navigate(url: String) {
        val id = _activeId.value
        updateTab(id) { it.copy(url = url) }
    }

    fun recordVisit(url: String, title: String) {
        prefs.addHistory(url, title)
        _history.value = prefs.history()
    }

    fun toggleBookmark(title: String, url: String) {
        prefs.toggleBookmark(title, url)
        _bookmarks.value = prefs.bookmarks()
    }

    fun isBookmarked(url: String): Boolean = prefs.isBookmarked(url)

    fun setAdBlock(on: Boolean) {
        prefs.adBlock = on
        _adBlock.value = on
    }

    fun setDesktop(on: Boolean) {
        prefs.desktopMode = on
        _desktop.value = on
    }

    fun setJs(on: Boolean) {
        prefs.javaScript = on
        _js.value = on
    }

    fun setImages(on: Boolean) {
        prefs.images = on
    }

    fun imagesOn(): Boolean = prefs.images

    fun setSearchEngine(engine: SearchEngine) {
        prefs.searchEngine = engine.key
    }

    fun engine(): SearchEngine = SearchEngine.of(prefs.searchEngine)

    fun setHomepage(url: String) {
        prefs.homepage = url
    }

    fun clearHistory() {
        prefs.clearHistory()
        _history.value = emptyList()
    }

    /** URL nahi lag raha to search karo. */
    fun resolveInput(input: String): String {
        val text = input.trim()
        if (text.isEmpty()) return prefs.homepage

        val looksLikeUrl = text.contains(" ") .not() &&
            (text.startsWith("http://") || text.startsWith("https://") ||
                text.contains(".") && !text.endsWith("."))

        return when {
            text.startsWith("http://") || text.startsWith("https://") -> text
            looksLikeUrl -> "https://$text"
            else -> engine().queryUrl + android.net.Uri.encode(text)
        }
    }
}
