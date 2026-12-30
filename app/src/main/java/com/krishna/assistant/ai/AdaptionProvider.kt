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
 *
 * Agar chuna hua model 5xx/429 de (provider down / rate limit), to app khud
 * doosre model par switch kar leta hai — user ko error nahi dikhta.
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
        history.takeLast(10).forEach { msg ->
            messages.put(JSONObject().put("role", msg.role).put("content", msg.text))
        }
        messages.put(JSONObject().put("role", "user").put("content", userText))

        val chain = buildList {
            add(model)
            MODELS.filter { it != model }.forEach { add(it) }
        }.take(3)

        var lastError = "Adaption: no model responded"

        for (candidate in chain) {
            val result = try {
                call(apiKey, candidate, messages)
            } catch (t: Throwable) {
                CallResult(null, t.message ?: "network error", retryNext = true)
            }

            if (result.text != null) return result.text

            lastError = result.error ?: lastError
            if (!result.retryNext) break
        }

        throw IllegalStateException(lastError)
    }

    private data class CallResult(
        val text: String?,
        val error: String? = null,
        val retryNext: Boolean = false
    )

    private fun call(apiKey: String, modelName: String, messages: JSONArray): CallResult {
        val body = JSONObject()
            .put("model", modelName)
            .put("messages", messages)
            .put("temperature", 0.85)
            .put("max_tokens", 400)
            .toString()

        fun send(): CallResult {
            val request = Request.Builder()
                .url(ENDPOINT)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(JSON))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()

                if (!response.isSuccessful) {
                    val friendly = friendlyError(response.code, raw)
                    return CallResult(
                        text = null,
                        error = friendly,
                        // 5xx = provider issue → agla model try karo
                        retryNext = response.code >= 500 || response.code == 429
                    )
                }

                val content = try {
                    JSONObject(raw)
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .optString("content", "")
                } catch (t: Throwable) {
                    ""
                }

                return if (content.isBlank()) {
                    CallResult(null, "Adaption: empty reply from $modelName", retryNext = true)
                } else {
                    CallResult(content.trim())
                }
            }
        }

        var result = send()

        // 429 — thoda ruk ke ek baar aur
        if (result.error?.contains("429") == true) {
            Thread.sleep(2000)
            result = send()
        }

        return result
    }

    private fun friendlyError(code: Int, raw: String): String {
        val message = try {
            JSONObject(raw).optString("message", "").ifBlank {
                JSONObject(raw).optJSONObject("error")?.optString("message", "").orEmpty()
            }
        } catch (t: Throwable) {
            ""
        }

        return when {
            code == 429 -> "Adaption 429: rate limit (free plan = 25/min)"
            code == 401 -> "Adaption 401: API key invalid"
            code == 402 || code == 403 -> "Adaption $code: credits/permission issue"
            code >= 500 -> "Adaption $code: model server down" +
                if (message.isNotBlank()) " ($message)" else ""
            message.isNotBlank() -> "Adaption $code: $message"
            else -> "Adaption $code"
        }
    }

    companion object {
        private const val ENDPOINT = "https://api.prod.adaptionlabs.ai/api/v1/chat/completions"
        private val JSON = "application/json; charset=utf-8".toMediaType()

        const val DEFAULT_MODEL = "glm-5.3-flash"

        val MODELS = listOf(
            "glm-5.3-flash",
            "gemma-4-31b-it",
            "deepseek-v4.1-flash-1017",
            "qwen3.5-397b",
            "glm-5.2"
        )

        fun describe(model: String): String = when (model) {
            "glm-5.3-flash" -> "Best default · cheap · 1M context · vision"
            "gemma-4-31b-it" -> "Cheapest · 256K · vision"
            "deepseek-v4.1-flash-1017" -> "Fast · cheap · 1M context · vision"
            "qwen3.5-397b" -> "Smartest · costly"
            "glm-5.2" -> "Big model · text only"
            else -> ""
        }
    }
}
