package com.krishna.assistant.ai

import com.krishna.assistant.security.KeyVault
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Adaption Labs — OpenAI-compatible hosted models.
 *
 * Endpoint : POST https://api.prod.adaptionlabs.ai/api/v1/chat/completions
 * Auth     : Authorization: Bearer pt_live_...
 * Free tier: 1250 credits (~ millions of tokens on flash models), 25 RPM
 *
 * Default model: glm-5.3-flash — sabse sasta + 1M context + image support.
 */
class AdaptionProvider(
    private val vault: KeyVault,
    private val modelProvider: () -> String,
    private val client: OkHttpClient = GeminiProvider.defaultClient()
) : AiProvider {

    override val id: String = "adaption"
    override val label: String = "Adaption"
    override val model: String get() = modelProvider().ifBlank { DEFAULT_MODEL }

    override fun isAvailable(): Boolean = vault.has(KeyVault.ADAPTION)

    override fun complete(system: String, history: List<ChatMessage>, userText: String): String {
        val apiKey = vault.get(KeyVault.ADAPTION)
        require(apiKey.isNotBlank()) { "Adaption key missing" }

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

        val attempt = { repeat: Boolean ->
            val request = Request.Builder()
                .url(ENDPOINT)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(JSON))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()

                if (response.code == 429 && !repeat) {
                    // Free tier 25 RPM — thoda ruk ke ek baar aur try karo
                    val waitMs = (response.header("Retry-After")?.toIntOrNull()?.times(1000L) ?: 2500L)
                        .coerceAtMost(6000L)
                    Thread.sleep(waitMs)
                    return@use Pair(429, raw)
                }

                if (!response.isSuccessful) {
                    throw IllegalStateException("Adaption ${response.code}: ${raw.take(160)}")
                }

                val content = JSONObject(raw)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .optString("content", "")

                if (content.isBlank()) throw IllegalStateException("Adaption: blank reply")
                return@use Pair(200, content.trim())
            }
        }

        var result = attempt(false)
        if (result.first == 429) result = attempt(true)
        if (result.first != 200) throw IllegalStateException("Adaption 429: rate limit")

        return result.second
    }

    companion object {
        private const val ENDPOINT = "https://api.prod.adaptionlabs.ai/api/v1/chat/completions"
        private val JSON = "application/json; charset=utf-8".toMediaType()

        const val DEFAULT_MODEL = "glm-5.3-flash"

        /** UI me dikhne wale models — credits/minute ke hisaab se sasta pehle. */
        val MODELS = listOf(
            "glm-5.3-flash",
            "gemma-4-31b-it",
            "deepseek-v4.1-flash-1017",
            "qwen3.5-397b",
            "glm-5.2"
        )

        fun describe(model: String): String = when (model) {
            "glm-5.3-flash" -> "Best default · sasta · 1M context · vision"
            "gemma-4-31b-it" -> "Sabse sasta · 256K · vision"
            "deepseek-v4.1-flash-1017" -> "Fast · sasta · 1M context · vision"
            "qwen3.5-397b" -> "Sabse smart · mehenga"
            "glm-5.2" -> "Bada model · sirf text · mehenga"
            else -> ""
        }
    }
}
