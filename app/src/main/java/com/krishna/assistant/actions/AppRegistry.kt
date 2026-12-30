package com.krishna.assistant.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.util.Locale

/** Installed apps dhoondhna + fuzzy naam matching ("insta", "yt", "wa"). */
object AppRegistry {

    private var cache: List<Pair<String, String>>? = null

    private val synonyms = mapOf(
        "wa" to "whatsapp",
        "wp" to "whatsapp",
        "whats" to "whatsapp",
        "insta" to "instagram",
        "instaa" to "instagram",
        "ig" to "instagram",
        "yt" to "youtube",
        "yutub" to "youtube",
        "utube" to "youtube",
        "fb" to "facebook",
        "tele" to "telegram",
        "tg" to "telegram",
        "gm" to "gmail",
        "map" to "maps",
        "gmap" to "maps",
        "chrome" to "chrome",
        "cam" to "camera",
        "calc" to "calculator",
        "settings" to "settings",
        "seting" to "settings",
        "photos" to "photos",
        "gallery" to "photos",
        "pay" to "paytm",
        "gpay" to "google pay",
        "upi" to "google pay",
        "spotify" to "spotify",
        "netflix" to "netflix",
        "hotstar" to "hotstar",
        "play" to "play store",
        "store" to "play store"
    )

    private val fillers = listOf(
        "kholo", "khol", "khol do", "kholna", "open", "open karo", "chala", "chalao",
        "start", "start karo", "launch", "app", "please", "plz", "boss", "krishna",
        "zara", "thoda", "abhi", "mujhe", "mera", "meri", "par", "pe", "me", "mein",
        "kar", "karo", "do", "de"
    )

    fun all(context: Context): List<Pair<String, String>> {
        cache?.let { return it }

        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            pm.queryIntentActivities(intent, 0)
        } catch (t: Throwable) {
            emptyList()
        }

        val list = resolved.mapNotNull { info ->
            val label = info.loadLabel(pm).toString()
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            label to pkg
        }.distinctBy { it.second }

        cache = list
        return list
    }

    fun launch(context: Context, pkg: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(pkg)
            ?: pm.getLeanbackLaunchIntentForPackage(pkg)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun openByQuery(context: Context, rawQuery: String): Pair<String, String>? {
        val query = normalize(rawQuery)
        if (query.isBlank()) return null

        val expanded = synonyms[query] ?: query
        val apps = all(context)

        val scored = apps.mapNotNull { pair ->
            val label = pair.first.lowercase(Locale.ROOT)
            val pkg = pair.second.lowercase(Locale.ROOT)
            val score = when {
                label == expanded -> 120
                label == query -> 110
                label.startsWith(expanded) -> 90
                label.startsWith(query) -> 85
                label.contains(expanded) -> 70
                label.contains(query) -> 65
                pkg.contains(expanded) -> 45
                pkg.contains(query) -> 40
                skeleton(label) == skeleton(expanded) -> 55
                skeleton(label).startsWith(skeleton(expanded)) -> 30
                else -> 0
            }
            if (score > 0) pair to score else null
        }.sortedByDescending { it.second }

        return scored.firstOrNull()?.first
    }

    /** Vowels hata ke consonant skeleton — "yootyooba" vs "youtube" match ho jaye. */
    private fun skeleton(text: String): String = text
        .replace(Regex("[^a-z0-9]"), "")
        .replace(Regex("[aeiou]"), "")

    private fun normalize(raw: String): String {
        var text = raw.lowercase(Locale.ROOT)
        fillers.sortedByDescending { it.length }.forEach { filler ->
            text = text.replace(Regex("\\b${Regex.escape(filler)}\\b"), " ")
        }
        return text.replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun invalidate() {
        cache = null
    }
}
