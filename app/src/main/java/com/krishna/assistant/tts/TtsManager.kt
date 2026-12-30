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

    // Edge do baar fail ho jaye to 10 min ke liye phone TTS — app kabhi latakta nahi
    private var edgeFailures = 0
    private var edgeCooldownUntil = 0L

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
        if (System.currentTimeMillis() < edgeCooldownUntil) {
            android.speak(text, SpeakOptions(null, ratePercent), cb)
            return
        }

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
            edgeFailures++
            if (edgeFailures >= 2) {
                edgeCooldownUntil = System.currentTimeMillis() + 10 * 60_000L
                edgeFailures = 0
            }
            cb.onInfo("Edge fail → phone TTS (${error ?: "no audio"})")
            android.speak(text, SpeakOptions(null, ratePercent), cb)
        } else {
            edgeFailures = 0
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
