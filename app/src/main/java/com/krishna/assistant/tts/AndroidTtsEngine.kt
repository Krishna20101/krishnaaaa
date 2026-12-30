package com.krishna.assistant.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Phone ka built-in TTS — offline, instant, kabhi fail nahi hota.
 * Hindi voice na mile to English voice se Hinglish bolta hai.
 */
class AndroidTtsEngine(private val context: Context) : TtsEngine {

    private var tts: TextToSpeech? = null
    private var initState: Boolean? = null
    private var hinduVoiceMissing = false

    private suspend fun ensureReady(): Boolean {
        initState?.let { return it }

        return suspendCancellableCoroutine { cont ->
            val engine = TextToSpeech(context) { status ->
                val ok = status == TextToSpeech.SUCCESS
                initState = ok
                if (ok) {
                    val res = tts?.setLanguage(Locale("hi", "IN"))
                    hinduVoiceMissing = res == TextToSpeech.LANG_MISSING_DATA ||
                        res == TextToSpeech.LANG_NOT_SUPPORTED
                    if (hinduVoiceMissing) tts?.setLanguage(Locale.US)
                }
                if (cont.isActive) cont.resume(ok)
            }
            tts = engine
        }
    }

    override suspend fun speak(text: String, opts: SpeakOptions, cb: SpeakCallbacks) {
        if (text.isBlank()) {
            cb.onDone()
            return
        }
        if (!ensureReady()) {
            cb.onError("Phone TTS start nahi hua")
            return
        }
        val engine = tts ?: run {
            cb.onError("Phone TTS available nahi")
            return
        }

        engine.setSpeechRate((1.0f + opts.ratePercent / 100f).coerceIn(0.5f, 2.0f))

        val utteranceId = UUID.randomUUID().toString()
        suspendCancellableCoroutine { cont ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    cb.onStart()
                }

                override fun onDone(id: String?) {
                    cb.onDone()
                    if (cont.isActive) cont.resume(Unit)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    cb.onError("Phone TTS error")
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onError(id: String?, errorCode: Int) {
                    cb.onError("Phone TTS error $errorCode")
                    if (cont.isActive) cont.resume(Unit)
                }
            })
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun isHindiMissing(): Boolean = hinduVoiceMissing

    override fun stop() {
        tts?.stop()
    }

    override fun release() {
        tts?.shutdown()
        tts = null
        initState = null
    }
}
