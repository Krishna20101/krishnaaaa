package com.krishna.assistant.memory

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Krishna ki yaaddasht — sab kuch phone me, koi cloud nahi.
 *  - facts    : "yaad rakho, mujhe chai pasand hai"
 *  - audit    : kis waqt kya action chala (transparency)
 */
class MemoryStore(context: Context) {

    private val file = File(context.filesDir, "krishna_memory.json")

    private fun load(): JSONObject = try {
        if (file.exists()) JSONObject(file.readText()) else JSONObject()
    } catch (t: Throwable) {
        JSONObject()
    }

    private fun save(json: JSONObject) {
        try {
            file.writeText(json.toString())
        } catch (t: Throwable) {
            // storage full / permission — chup-chaap ignore
        }
    }

    // ---------- Facts ----------

    fun addFact(fact: String) {
        val json = load()
        val facts = json.optJSONArray("facts") ?: JSONArray()
        val clean = fact.trim()
        if (clean.isBlank()) return

        for (i in 0 until facts.length()) {
            if (facts.optString(i).equals(clean, ignoreCase = true)) return
        }
        facts.put(clean)
        json.put("facts", facts)
        save(json)
    }

    fun facts(): List<String> {
        val array = load().optJSONArray("facts") ?: return emptyList()
        return (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }
    }

    fun forgetAll() {
        val json = load()
        json.put("facts", JSONArray())
        save(json)
    }

    fun factsForPrompt(max: Int = 12): String =
        facts().takeLast(max).joinToString("\n") { "- $it" }

    // ---------- Audit log ----------

    fun log(action: String) {
        val json = load()
        val audit = json.optJSONArray("audit") ?: JSONArray()
        val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date())
        audit.put("$stamp · $action")

        val trimmed = JSONArray()
        val start = (audit.length() - 200).coerceAtLeast(0)
        for (i in start until audit.length()) trimmed.put(audit.optString(i))

        json.put("audit", trimmed)
        save(json)
    }

    fun audit(limit: Int = 40): List<String> {
        val array = load().optJSONArray("audit") ?: return emptyList()
        val list = (0 until array.length()).map { array.optString(it) }
        return list.takeLast(limit).reversed()
    }
}
