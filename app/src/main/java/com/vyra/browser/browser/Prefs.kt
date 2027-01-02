package com.vyra.browser.browser

import android.content.Context

/** Chhoti settings store (SharedPreferences). */
class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("vyra_prefs", Context.MODE_PRIVATE)

    var homepage: String
        get() = sp.getString(KEY_HOME, "https://www.google.com") ?: "https://www.google.com"
        set(v) = sp.edit().putString(KEY_HOME, v).apply()

    var searchEngine: String
        get() = sp.getString(KEY_ENGINE, "google") ?: "google"
        set(v) = sp.edit().putString(KEY_ENGINE, v).apply()

    var adBlock: Boolean
        get() = sp.getBoolean(KEY_ADBLOCK, true)
        set(v) = sp.edit().putBoolean(KEY_ADBLOCK, v).apply()

    var desktopMode: Boolean
        get() = sp.getBoolean(KEY_DESKTOP, false)
        set(v) = sp.edit().putBoolean(KEY_DESKTOP, v).apply()

    var javaScript: Boolean
        get() = sp.getBoolean(KEY_JS, true)
        set(v) = sp.edit().putBoolean(KEY_JS, v).apply()

    var images: Boolean
        get() = sp.getBoolean(KEY_IMAGES, true)
        set(v) = sp.edit().putBoolean(KEY_IMAGES, v).apply()

    var folderUri: String
        get() = sp.getString(KEY_FOLDER, "") ?: ""
        set(v) = sp.edit().putString(KEY_FOLDER, v).apply()

    // ---------- history ----------

    fun addHistory(url: String, title: String) {
        if (url.startsWith("about:") || url.startsWith("data:")) return
        val line = "${System.currentTimeMillis()}|${title.replace("|", " ")}|$url"
        val all = sp.getString(KEY_HISTORY, "").orEmpty().lines().filter { it.isNotBlank() }
        val next = (listOf(line) + all.filterNot { it.endsWith("|$url") }).take(300)
        sp.edit().putString(KEY_HISTORY, next.joinToString("\n")).apply()
    }

    fun history(): List<Triple<Long, String, String>> =
        sp.getString(KEY_HISTORY, "").orEmpty().lines()
            .filter { it.split("|").size >= 3 }
            .mapNotNull { line ->
                val parts = line.split("|")
                val time = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                Triple(time, parts[1], parts[2])
            }

    fun clearHistory() = sp.edit().remove(KEY_HISTORY).apply()

    // ---------- bookmarks ----------

    fun bookmarks(): List<Pair<String, String>> =
        sp.getString(KEY_BOOKMARKS, "").orEmpty().lines()
            .filter { it.contains("|") }
            .map { it.substringBefore("|") to it.substringAfter("|") }

    fun isBookmarked(url: String): Boolean = bookmarks().any { it.second == url }

    fun toggleBookmark(title: String, url: String) {
        val list = bookmarks().toMutableList()
        val existing = list.firstOrNull { it.second == url }
        if (existing != null) list.remove(existing) else list.add(title.replace("|", " ") to url)
        sp.edit()
            .putString(KEY_BOOKMARKS, list.joinToString("\n") { "${it.first}|${it.second}" })
            .apply()
    }

    fun clearAll() = sp.edit().clear().apply()

    private companion object {
        const val KEY_HOME = "homepage"
        const val KEY_ENGINE = "engine"
        const val KEY_ADBLOCK = "adblock"
        const val KEY_DESKTOP = "desktop"
        const val KEY_JS = "javascript"
        const val KEY_IMAGES = "images"
        const val KEY_HISTORY = "history"
        const val KEY_BOOKMARKS = "bookmarks"
        const val KEY_FOLDER = "folder_uri"
    }
}
