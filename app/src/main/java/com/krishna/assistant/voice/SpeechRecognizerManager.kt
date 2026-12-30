package com.krishna.assistant.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Hinglish speech-to-text (Android ka built-in recognizer, hi-IN).
 * Free, koi key nahi. Partial results se live text milta hai.
 *
 * NOTE: main thread se hi start/stop karna hai (SpeechRecognizer ka rule).
 */
class SpeechRecognizerManager(private val context: Context) {

    var onPartial: ((String) -> Unit)? = null
    var onResult: ((String) -> Unit)? = null
    var onError: ((Int) -> Unit)? = null
    var onReady: (() -> Unit)? = null
    var onEndOfSpeech: (() -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    fun isListening(): Boolean = listening

    fun start() {
        if (listening) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError?.invoke(ERROR_NOT_AVAILABLE)
            return
        }

        destroyRecognizer()
        listening = true

        val engine = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = engine
        engine.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onReady?.invoke()
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                onEndOfSpeech?.invoke()
            }

            override fun onError(error: Int) {
                listening = false
                onError?.invoke(error)
                destroyRecognizer()
            }

            override fun onResults(results: Bundle?) {
                listening = false
                val list = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                destroyRecognizer()

                val text = pickBest(list)
                if (text.isNotBlank()) onResult?.invoke(text)
                else onError?.invoke(SpeechRecognizer.ERROR_NO_MATCH)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) onPartial?.invoke(text)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            // en-IN: Hinglish ko Latin letters me likhta hai (hi-IN Devanagari deta hai
            // aur "tum kaun ho" → "tuma kauna ho" jaisa tootti hai).
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 500L)
        }

        main.post {
            try {
                engine.startListening(intent)
            } catch (t: Throwable) {
                listening = false
                onError?.invoke(SpeechRecognizer.ERROR_CLIENT)
            }
        }
    }

    fun stop() {
        listening = false
        main.post {
            runCatching { recognizer?.stopListening() }
        }
    }

    fun cancel() {
        listening = false
        main.post { destroyRecognizer() }
    }

    /** 4 candidates me se sabse kaam ka chuno. */
    private fun pickBest(candidates: List<String>): String {
        if (candidates.isEmpty()) return ""

        val cleaned = candidates.map { clean(it) }.filter { it.isNotBlank() }
        if (cleaned.isEmpty()) return ""

        val commandWords = listOf(
            "khol", "kholo", "open", "torch", "volume", "brightness", "call", "whatsapp",
            "message", "bhej", "alarm", "reminder", "yaad", "note", "screen", "padh",
            "krishna", "briefing", "band", "chalu", "search", "dhundh", "battery"
        )

        return cleaned.maxByOrNull { text ->
            var score = text.length
            val lower = text.lowercase()
            commandWords.count { lower.contains(it) }.let { score += it * 40 }
            if (lower.startsWith("krishna")) score += 30
            score
        } ?: cleaned.first()
    }

    private fun clean(text: String): String = text
        .replace(Regex("\\s+"), " ")
        .trim()
        .trim(',', '.', '!', '?', '-')

    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    companion object {
        const val ERROR_NOT_AVAILABLE = -999
    }
}
