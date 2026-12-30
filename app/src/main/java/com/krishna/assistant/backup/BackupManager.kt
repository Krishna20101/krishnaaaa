package com.krishna.assistant.backup

import android.content.Context
import org.json.JSONObject
import java.io.File

/** Memory + notes + reminders ka backup (ek JSON). */
object BackupManager {

    private val files = listOf(
        "krishna_memory.json",
        "krishna_notes.txt",
        "krishna_reminders.json"
    )

    fun export(context: Context): String {
        val root = JSONObject()
        root.put("app", "krishna")
        root.put("version", 1)
        root.put("exported_at", System.currentTimeMillis())

        val data = JSONObject()
        files.forEach { name ->
            val file = File(context.filesDir, name)
            data.put(name, if (file.exists()) file.readText() else "")
        }
        root.put("files", data)
        return root.toString(2)
    }

    fun import(context: Context, json: String): Boolean {
        return try {
            val root = JSONObject(json)
            if (root.optString("app") != "krishna") return false
            val data = root.optJSONObject("files") ?: return false

            files.forEach { name ->
                val content = data.optString(name, "")
                if (content.isNotBlank()) {
                    File(context.filesDir, name).writeText(content)
                }
            }
            true
        } catch (t: Throwable) {
            false
        }
    }
}
