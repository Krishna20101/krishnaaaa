package com.krishna.assistant.ai

import com.krishna.assistant.actions.ActionSpec
import com.krishna.assistant.actions.PlannedAction
import org.json.JSONObject

/**
 * Natural language → structured action plan.
 * AI (Adaption/Gemini/...) se JSON plan mangwata hai, taaki "youtube kholo aur
 * usme hello search karo" jaisi line bhi sahi samajh me aaye.
 */
class CommandPlanner(private val router: AiRouter) {

    suspend fun plan(command: String, history: List<ChatMessage> = emptyList()): List<PlannedAction>? {
        if (command.isBlank()) return null

        val result = router.complete(
            system = ActionSpec.PLANNER_SYSTEM,
            history = history.takeLast(10),
            userText = command
        )
        if (!result.ok) return null

        return parse(result.text.orEmpty())
    }

    private fun parse(raw: String): List<PlannedAction>? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null

        return try {
            val json = JSONObject(raw.substring(start, end + 1))
            val array = json.optJSONArray("actions") ?: return null
            if (array.length() == 0) return null

            val actions = mutableListOf<PlannedAction>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("action", "").trim().lowercase()
                if (name.isBlank() || name !in ActionSpec.ALLOWED) continue

                val args = mutableMapOf<String, String>()
                obj.keys().forEach { key ->
                    if (key == "action") return@forEach
                    val value = obj.opt(key)
                    if (value != null && value != JSONObject.NULL) args[key] = value.toString()
                }
                actions += PlannedAction(name, args)
            }

            actions.ifEmpty { null }
        } catch (t: Throwable) {
            null
        }
    }
}
