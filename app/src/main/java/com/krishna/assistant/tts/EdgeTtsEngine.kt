package com.krishna.assistant.tts

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Microsoft Edge ki neural voices — free, koi API key nahi.
 * Hindi: hi-IN-MadhurNeural (male) / hi-IN-SwaraNeural (female).
 *
 * Ye unofficial endpoint hai (Edge ke "Read Aloud" ka hi protocol), isliye
 * har jagah TtsManager se phone-TTS fallback hota hai.
 */
class EdgeTtsEngine(private val context: Context) : TtsEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var lastError: String? = null
    private var player: MediaPlayer? = null
    private var socket: WebSocket? = null

    override suspend fun speak(text: String, opts: SpeakOptions, cb: SpeakCallbacks) =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) {
                cb.onDone()
                return@withContext
            }
            val voice = opts.voice ?: VOICE_MALE

            // 1) Cache hit? → internet ke bina turant bolo
            val cached = cacheFile(text, voice, opts.ratePercent)
            if (cached.exists() && cached.length() > 1000) {
                playFile(cached, cb, deleteAfter = false)
                return@withContext
            }

            val audio: ByteArray? = try {
                withTimeoutOrNull(16_000L) { fetchAudio(text, voice, opts.ratePercent) }
            } catch (t: Throwable) {
                null
            }

            if (audio == null || audio.size < 1000) {
                cb.onError(lastError ?: "Edge TTS se audio nahi mila")
                return@withContext
            }

            val file = cacheFile(text, voice, opts.ratePercent)
            try {
                file.parentFile?.mkdirs()
                file.writeBytes(audio)
                trimCache()
                playFile(file, cb, deleteAfter = false)
            } catch (t: Throwable) {
                cb.onError(t.message ?: "Audio save/play fail")
            }
        }

    // ---------- Network ----------

    private suspend fun fetchAudio(
        text: String,
        voice: String,
        ratePercent: Int
    ): ByteArray? = suspendCancellableCoroutine { cont ->

        val buffer = ByteArrayOutputStream()
        var finished = false

        fun finish(result: ByteArray?) {
            if (finished) return
            finished = true
            runCatching { socket?.close(1000, "done") }
            if (cont.isActive) cont.resume(result)
        }

        val connectionId = UUID.randomUUID().toString().replace("-", "")
        val request = Request.Builder()
            .url(buildUrl(connectionId))
            .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0"
            )
            .build()

        socket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(configMessage())
                webSocket.send(ssmlMessage(text, voice, ratePercent))
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val data = bytes.toByteArray()
                if (data.size < 3) return
                val headerLen = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
                if (data.size < 2 + headerLen) return
                val header = String(data, 2, headerLen, Charsets.UTF_8)
                if (header.contains("Path:audio")) {
                    buffer.write(data, 2 + headerLen, data.size - 2 - headerLen)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("Path:turn.end")) finish(buffer.toByteArray())
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                lastError = response?.code?.let { "Edge HTTP $it" } ?: (t.message ?: "Edge connect fail")
                finish(null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                val data = buffer.toByteArray()
                finish(if (data.isNotEmpty()) data else null)
            }
        })

        cont.invokeOnCancellation {
            runCatching { socket?.cancel() }
        }
    }

    private fun buildUrl(connectionId: String): String {
        val gec = secMsGec()
        return "$WSS_URL" +
            "?TrustedClientToken=$TRUSTED_CLIENT_TOKEN" +
            "&Sec-MS-GEC=$gec" +
            "&Sec-MS-GEC-Version=1-$CHROMIUM_VERSION" +
            "&ConnectionId=$connectionId"
    }

    /** Microsoft ne 2024 me ye token mandatory kiya — 5 min window ka SHA256. */
    private fun secMsGec(): String {
        // Windows FILETIME ticks (100ns units) from 1601 — phir 5 min window par round down.
        // Pehle hum seconds hash kar rahe the, isliye Microsoft 403 de raha tha.
        var ticks = (System.currentTimeMillis() / 1000 + WINDOWS_EPOCH_OFFSET_SEC) * 10_000_000L
        ticks -= ticks % 3_000_000_000L

        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$ticks$TRUSTED_CLIENT_TOKEN".toByteArray(Charsets.US_ASCII))
        return digest.joinToString("") { "%02X".format(it) }
    }

    private fun configMessage(): String = buildString {
        append("X-Timestamp:").append(timestamp()).append("\r\n")
        append("Content-Type:application/json; charset=utf-8\r\n")
        append("Path:speech.config\r\n\r\n")
        append(
            """{"context":{"synthesis":{"audio":{"metadataoptions":""" +
                """{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"true"},""" +
                """"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}"""
        )
    }

    private fun ssmlMessage(text: String, voice: String, ratePercent: Int): String {
        val rate = when {
            ratePercent > 0 -> "+$ratePercent%"
            ratePercent < 0 -> "$ratePercent%"
            else -> "+0%"
        }
        return buildString {
            append("X-RequestId:").append(UUID.randomUUID().toString().replace("-", "")).append("\r\n")
            append("Content-Type:application/ssml+xml\r\n")
            append("X-Timestamp:").append(timestamp()).append("Z\r\n")
            append("Path:ssml\r\n\r\n")
            append("<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='hi-IN'>")
            append("<voice name='").append(voice).append("'>")
            append("<prosody pitch='+0Hz' rate='").append(rate).append("' volume='+0%'>")
            append(escapeXml(text))
            append("</prosody></voice></speak>")
        }
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun timestamp(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    // ---------- Cache ----------

    /** Ek hi line dobara boli jaye to download nahi — file se chalti hai. */
    private fun cacheFile(text: String, voice: String, rate: Int): File {
        val key = "${voice}_${rate}_${text}".hashCode().toString() + "_" +
            text.length + "_" + (text.hashCode() and 0xffff)
        return File(File(context.filesDir, "tts_cache"), "tts_$key.mp3")
    }

    private fun trimCache() {
        runCatching {
            val dir = File(context.filesDir, "tts_cache")
            val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return
            if (files.size > MAX_CACHE_FILES) {
                files.take(files.size - MAX_CACHE_FILES).forEach { it.delete() }
            }
        }
    }

    // ---------- Playback ----------

    private fun playFile(file: File, cb: SpeakCallbacks, deleteAfter: Boolean = true) {
        runCatching { player?.release() }
        val mp = MediaPlayer()
        player = mp
        mp.setOnPreparedListener {
            cb.onStart()
            it.start()
        }
        mp.setOnCompletionListener {
            cb.onDone()
            if (deleteAfter) runCatching { file.delete() }
        }
        mp.setOnErrorListener { _, _, _ ->
            cb.onError("Audio playback failed")
            if (deleteAfter) runCatching { file.delete() }
            true
        }
        try {
            mp.setDataSource(file.absolutePath)
            mp.prepareAsync()
        } catch (t: Throwable) {
            cb.onError(t.message ?: "Audio error")
            runCatching { file.delete() }
        }
    }

    override fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { socket?.cancel() }
    }

    override fun release() {
        stop()
        runCatching { client.dispatcher.executorService.shutdown() }
    }

    companion object {
        const val VOICE_MALE = "hi-IN-MadhurNeural"
        const val VOICE_FEMALE = "hi-IN-SwaraNeural"

        private const val WSS_URL =
            "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1"
        private const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
        private const val CHROMIUM_VERSION = "130.0.2849.68"
        private const val WINDOWS_EPOCH_OFFSET_SEC = 11_644_473_600L
        private const val MAX_CACHE_FILES = 250
    }
}
