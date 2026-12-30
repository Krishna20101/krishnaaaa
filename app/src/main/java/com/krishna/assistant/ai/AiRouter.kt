package com.krishna.assistant.ai

import com.krishna.assistant.security.KeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Multi-provider router: jo key available hai wahi try hoti hai,
 * fail ho to agla. User ko sirf ek line dikhti hai — kaam ho jata hai.
 *
 * Priority: Adaption → Mercury → Gemini → Groq → OpenAI
 */
class AiRouter(
    vault: KeyVault,
    adaptionModel: () -> String = { AdaptionProvider.DEFAULT_MODEL }
) {

    private val providers: List<AiProvider> = listOf(
        AdaptionProvider(vault = vault, modelProvider = adaptionModel),
        OpenAiCompatProvider(
            id = "mercury",
            label = "Mercury",
            baseUrl = "https://api.inceptionlabs.ai/v1",
            model = "mercury-2",
            vaultKey = KeyVault.MERCURY,
            vault = vault
        ),
        GeminiProvider(vault),
        OpenAiCompatProvider(
            id = "groq",
            label = "Groq",
            baseUrl = "https://api.groq.com/openai/v1",
            model = "llama-3.3-70b-versatile",
            vaultKey = KeyVault.GROQ,
            vault = vault
        ),
        OpenAiCompatProvider(
            id = "openai",
            label = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            model = "gpt-4o-mini",
            vaultKey = KeyVault.OPENAI,
            vault = vault
        )
    )

    val hasAnyKey: Boolean get() = providers.any { it.isAvailable() }

    fun activeLabels(): List<String> = providers.filter { it.isAvailable() }.map { it.label }

    suspend fun complete(
        system: String,
        history: List<ChatMessage>,
        userText: String
    ): AiResult = withContext(Dispatchers.IO) {
        val active = providers.filter { it.isAvailable() }
        if (active.isEmpty()) {
            return@withContext AiResult(
                error = "Koi AI key set nahi hai — Settings → AI Keys me daalo"
            )
        }

        val errors = StringBuilder()
        for (provider in active) {
            try {
                val text = provider.complete(system, history, userText)
                if (text.isNotBlank()) {
                    return@withContext AiResult(text = text, provider = provider.label)
                }
            } catch (t: Throwable) {
                errors.append(provider.label).append(": ")
                    .append(t.message?.take(80) ?: "error").append("\n")
            }
        }

        AiResult(error = errors.toString().trim().ifBlank { "AI se jawab nahi mila" })
    }
}
