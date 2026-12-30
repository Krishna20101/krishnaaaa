package com.krishna.assistant.tts

import android.content.Context
import com.krishna.assistant.data.EngineId

/**
 * Central voice router.
 *  Edge (male/female) → fail hua to phone TTS. App kabhi chup nahi baithta.
 */
class TtsManager(context: Context) {

    private val edge = EdgeTtsEngine(context.applicationContext)
    private val android = AndroidTtsEngine(context.applicationContext)

    var engineId: EngineId = EngineId.EDGE_MALE

    suspend fun speak(text: String, ratePercent: Int, cb: SpeakCallbacks) {
        when (engineId) {
            EngineId.EDGE_MALE -> edgeThenFallback(text, EdgeTtsEngine.VOICE_MALE, ratePercent, cb)
            EngineId.EDGE_FEMALE -> edgeThenFallback(text, EdgeTtsEngine.VOICE_FEMALE, ratePercent, cb)
            else -> android.speak(text, SpeakOptions(null, ratePercent), cb)
        }
    }

    private suspend fun edgeThenFallback(
        text: String,
        voice: String,
        ratePercent: Int,
        cb: SpeakCallbacks
    ) {
        var started = false
        var error: String? = null

        edge.speak(
            text = text,
            opts = SpeakOptions(voice, ratePercent),
            cb = SpeakCallbacks(
                onStart = {
                    started = true
                    cb.onStart()
                },
                onDone = cb.onDone,
                onError = { error = it }
            )
        )

        if (!started) {
            cb.onInfo("Edge fail → phone TTS (${error ?: "no audio"})")
            android.speak(text, SpeakOptions(null, ratePercent), cb)
        }
    }

    fun stop() {
        edge.stop()
        android.stop()
    }

    fun release() {
        edge.release()
        android.release()
    }
}
