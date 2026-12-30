package com.krishna.assistant.memory

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "note likho …" — simple local notes. */
class NotesStore(context: Context) {

    private val file = File(context.filesDir, "krishna_notes.txt")

    fun add(text: String): Int {
        val clean = text.trim()
        if (clean.isBlank()) return count()
        val stamp = SimpleDateFormat("d MMM", Locale.US).format(Date())
        try {
            file.appendText("[$stamp] $clean\n")
        } catch (t: Throwable) {
            // ignore
        }
        return count()
    }

    fun list(limit: Int = 10): List<String> {
        if (!file.exists()) return emptyList()
        return try {
            file.readLines().filter { it.isNotBlank() }.takeLast(limit)
        } catch (t: Throwable) {
            emptyList()
        }
    }

    fun count(): Int = list(Int.MAX_VALUE).size

    fun clear() {
        file.delete()
    }
}
