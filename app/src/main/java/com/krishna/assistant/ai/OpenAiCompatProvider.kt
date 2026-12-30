package com.krishna.assistant.ai

import com.krishna.assistant.security.KeyVault
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * OpenAI-compatible chat completions.
 * Ek hi class se Mercury, Groq aur OpenAI — sab chalte hain.
 */
class OpenAiCompatProvider(
    override val id: String,
    override val label: String,
    private val baseUrl: String,
    override val model: String,
    private val vaultKey: String,
    private val vault: KeyVault,
    private val client: OkHttpClient = GeminiProvider.defaultClient()
) : AiProvider {

    override fun isAvailable(): Boolean = vault.has(vaultKey)

    override fun complete(system: String, history: List<ChatMessage>, userText: String): String {
        val apiKey = vault.get(vaultKey)
        require(apiKey.isNotBlank()) { "$label key missing" }

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", system))
        history.takeLast(8).forEach { msg ->
            messages.put(JSONObject().put("role", msg.role).put("content", msg.text))
        }
        messages.put(JSONObject().put("role", "user").put("content", userText))

        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.85)
            .put("max_tokens", 512)
            .toString()

        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(JSON))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("$label ${response.code}: ${raw.take(160)}")
            }
            val content = JSONObject(raw)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .optString("content", "")

            return content.trim().ifBlank { throw IllegalStateException("$label: blank reply") }
        }
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
