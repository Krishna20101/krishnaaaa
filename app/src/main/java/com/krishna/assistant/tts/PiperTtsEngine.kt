package com.krishna.assistant.tts

import android.content.Context
import android.media.MediaPlayer
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Piper (VITS) neural TTS — 100% on-device, internet ke bina.
 *
 * Model ek hi baar download hota hai (int8, ~25 MB) aur filesDir me permanent
 * rehta hai. Uske baad har line offline banti hai.
 *
 * Engine: sherpa-onnx (espeak-ng phonemizer ke saath).
 */
class PiperTtsEngine(private val context: Context) : TtsEngine {

    enum class Voice(val dirName: String, val url: String) {
        MALE(
            "hi_IN-pratham-medium-int8",
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-pratham-medium-int8.tar.bz2"
        ),
        FEMALE(
            "hi_IN-priyamvada-medium-int8",
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-priyamvada-medium-int8.tar.bz2"
        )
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(600, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var engine: OfflineTts? = null

    @Volatile
    private var loadedVoice: Voice? = null

    @Volatile
    private var lastError: String? = null

    private var player: MediaPlayer? = null

    // ---------- Model management ----------

    fun isReady(voice: Voice): Boolean = modelDir(voice)?.let { File(it, "model.onnx").exists() } == true

    fun modelSizeMb(voice: Voice): Long {
        val dir = File(modelsRoot(), voice.dirName)
        if (!dir.exists()) return 0
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / (1024 * 1024)
    }

    private fun modelsRoot(): File = File(context.filesDir, "piper").apply { mkdirs() }

    private fun modelDir(voice: Voice): String? {
        val root = File(modelsRoot(), voice.dirName)
        if (!root.exists()) return null
        val direct = File(root, "model.onnx")
        if (direct.exists()) return root.absolutePath
        return root.walkTopDown().firstOrNull { it.name == "model.onnx" }?.parentFile?.absolutePath
    }

    /** Download + extract — sirf ek baar. Progress 0..100 callback. */
    suspend fun download(voice: Voice, onProgress: (Int, String) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (isReady(voice)) {
            onProgress(100, "Voice model already downloaded")
            return@withContext true
        }

        val archive = File(File(context.cacheDir, "piper_dl").apply { mkdirs() }, "${voice.dirName}.tar.bz2")
        try {
            onProgress(0, "Downloading voice model…")

            val request = Request.Builder().url(voice.url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    lastError = "Download failed: HTTP ${response.code}"
                    onProgress(0, lastError!!)
                    return@withContext false
                }

                val body = response.body ?: run {
                    lastError = "Empty download"
                    return@withContext false
                }
                val total = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(archive).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        var lastPercent = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) {
                                val percent = (written * 100 / total).toInt()
                                if (percent != lastPercent && percent % 5 == 0) {
                                    lastPercent = percent
                                    onProgress(percent, "Downloading voice model $percent%")
                                }
                            }
                        }
                    }
                }
            }

            onProgress(96, "Installing voice model…")
            extract(archive, File(modelsRoot(), voice.dirName))
            archive.delete()

            if (!isReady(voice)) {
                lastError = "Model files missing after extract"
                onProgress(0, lastError!!)
                return@withContext false
            }

            onProgress(100, "Voice model ready (offline)")
            true
        } catch (t: Throwable) {
            lastError = t.message ?: "Download error"
            onProgress(0, lastError!!)
            false
        }
    }

    private fun extract(archive: File, targetRoot: File) {
        targetRoot.mkdirs()
        BZip2CompressorInputStream(archive.inputStream().buffered(), true).use { bzip ->
            TarArchiveInputStream(bzip).use { tar ->
                while (true) {
                    val entry = tar.nextEntry ?: break
                    val name = entry.name.removePrefix("./")
                    if (name.isBlank()) continue

                    val target = File(targetRoot, name)
                    if (!target.canonicalPath.startsWith(targetRoot.canonicalPath)) continue

                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else if (entry.isSymbolicLink.not() && entry.size > 0) {
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { out -> tar.copyTo(out) }
                    }
                }
            }
        }
    }

    // ---------- Speak ----------

    override suspend fun speak(text: String, opts: SpeakOptions, cb: SpeakCallbacks) {
        if (text.isBlank()) {
            cb.onDone()
            return
        }

        val voice = when (opts.voice) {
            FEMALE_ID -> Voice.FEMALE
            else -> Voice.MALE
        }

        if (!isReady(voice)) {
            cb.onError("Voice model not downloaded (Settings → Piper)")
            return
        }

        val wav = withContext(Dispatchers.IO) { synthToFile(text, voice, opts.ratePercent) }
        if (wav == null) {
            cb.onError(lastError ?: "Piper synthesis failed")
            return
        }
        playFile(wav, cb)
    }

    private fun synthToFile(text: String, voice: Voice, ratePercent: Int): File? {
        val cacheDir = File(context.filesDir, "piper_cache").apply { mkdirs() }
        val key = (voice.name + ratePercent + text).hashCode()
        val out = File(cacheDir, "piper_$key.wav")
        if (out.exists() && out.length() > 1000) return out

        return try {
            val tts = ensureEngine(voice) ?: return null
            val speed = (1.0f + ratePercent / 100f).coerceIn(0.6f, 1.8f)
            val audio = tts.generate(text = cleanForTts(text), sid = 0, speed = speed)
            if (audio.samples.isEmpty()) {
                lastError = "Piper returned empty audio"
                return null
            }
            audio.save(out.absolutePath)
            trimCache(cacheDir)
            if (out.exists()) out else null
        } catch (t: Throwable) {
            lastError = t.message ?: "Piper error"
            null
        }
    }

    private fun ensureEngine(voice: Voice): OfflineTts? {
        engine?.let { if (loadedVoice == voice) return it }

        engine?.release()
        engine = null

        val dir = modelDir(voice) ?: run {
            lastError = "Model directory missing"
            return null
        }

        return try {
            val config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = File(dir, "model.onnx").absolutePath,
                        tokens = File(dir, "tokens.txt").absolutePath,
                        dataDir = File(dir, "espeak-ng-data").absolutePath
                    ),
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                ),
                maxNumSentences = 1
            )
            val created = OfflineTts(config = config)
            engine = created
            loadedVoice = voice
            created
        } catch (t: Throwable) {
            lastError = t.message ?: "Model load failed"
            null
        }
    }

    /** Emoji/markdown hata do — TTS inhe bol nahi sakta. */
    private fun cleanForTts(text: String): String = text
        .replace(Regex("[\\uD800-\\uDFFF]"), " ")
        .replace(Regex("[*_#`>]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun trimCache(dir: File) {
        runCatching {
            val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return
            if (files.size > 120) files.take(files.size - 120).forEach { it.delete() }
        }
    }

    private fun playFile(file: File, cb: SpeakCallbacks) {
        runCatching { player?.release() }
        val mp = MediaPlayer()
        player = mp
        mp.setOnPreparedListener {
            cb.onStart()
            it.start()
        }
        mp.setOnCompletionListener { cb.onDone() }
        mp.setOnErrorListener { _, _, _ ->
            cb.onError("Piper playback failed")
            true
        }
        try {
            mp.setDataSource(file.absolutePath)
            mp.prepareAsync()
        } catch (t: Throwable) {
            cb.onError(t.message ?: "Piper playback error")
        }
    }

    override fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    override fun release() {
        stop()
        runCatching { engine?.release() }
        engine = null
    }

    companion object {
        const val MALE_ID = "piper_male"
        const val FEMALE_ID = "piper_female"
    }
}
