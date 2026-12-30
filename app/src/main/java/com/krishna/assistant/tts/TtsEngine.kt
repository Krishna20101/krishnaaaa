package com.krishna.assistant.tts

/** Har TTS engine isi contract ko follow karta hai — naya engine add karna aasan. */
interface TtsEngine {

    /** Text ko awaaz me badal ke baja do. Suspend hota hai jab tak play shuru na ho jaye. */
    suspend fun speak(text: String, opts: SpeakOptions, cb: SpeakCallbacks)

    fun stop()

    fun release()
}

data class SpeakOptions(
    /** hi-IN voice name (Edge ke liye). Null = engine ka default. */
    val voice: String? = null,
    /** -50 .. +50 percent */
    val ratePercent: Int = 0
)

class SpeakCallbacks(
    val onStart: () -> Unit = {},
    val onDone: () -> Unit = {},
    val onError: (String) -> Unit = {},
    /** UI ke liye info (jaise "Edge fail → phone TTS") */
    val onInfo: (String) -> Unit = {}
)
