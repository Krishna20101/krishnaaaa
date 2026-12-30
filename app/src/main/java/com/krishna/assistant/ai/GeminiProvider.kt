package com.krishna.assistant.ai

import com.krishna.assistant.security.KeyVault
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Google Gemini — fastest free tier, bahut achha Hinglish.
 * Key Settings se aati hai (encrypted), APK me kabhi nahi.
 */
class GeminiProvider(
    private val vault: KeyVault,
    private val client: OkHttpClient = defaultClient()
) : AiProvider {

    override val id = "gemini"
    override val label = "Gemini"
    override val model = "gemini-flash-latest"

    override fun isAvailable(): Boolean = vault.has(KeyVault.GEMINI)

    override fun complete(system: String, history: List<ChatMessage>, userText: String): String {
        val apiKey = vault.get(KeyVault.GEMINI)
        require(apiKey.isNotBlank()) { "Gemini key missing" }

        val contents = JSONArray()
        history.takeLast(8).forEach { msg ->
            contents.put(
                JSONObject()
                    .put("role", if (msg.role == "assistant") "model" else "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
            )
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userText)))
        )

        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.85).put("maxOutputTokens", 512))
            .toString()

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(JSON))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Gemini ${response.code}: ${raw.take(160)}")
            }
            val candidates = JSONObject(raw).optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini: empty response")
            if (candidates.length() == 0) throw IllegalStateException("Gemini: no candidate")

            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Gemini: no parts")

            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                sb.append(parts.getJSONObject(i).optString("text", ""))
            }
            return sb.toString().trim().ifBlank { throw IllegalStateException("Gemini: blank reply") }
        }
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(75, TimeUnit.SECONDS)
            .build()
    }
}
