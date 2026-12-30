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

    enum class Voice(val dirName: String, val url: String, val altUrl: String? = null) {
        MALE(
            "hi_IN-pratham-medium-int8",
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-pratham-medium-int8.tar.bz2",
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-rohan-medium-int8.tar.bz2"
        ),
        FEMALE(
            "hi_IN-priyamvada-medium-int8",
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-priyamvada-medium-int8.tar.bz2",
            null
        )
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)   // bade file — overall limit nahi
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var engine: OfflineTts? = null

    @Volatile
    private var loadedVoice: Voice? = null

    @Volatile
    private var lastError: String? = null

    fun lastErrorText(): String = lastError ?: ""
    fun isModelReady(voice: Voice): Boolean = isReady(voice)

    private var player: MediaPlayer? = null

    // ---------- Model management ----------

    fun isReady(voice: Voice): Boolean = modelDir(voice) != null

    fun modelSizeMb(voice: Voice): Long {
        val dir = File(modelsRoot(), voice.dirName)
        if (!dir.exists()) return 0
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / (1024 * 1024)
    }

    private fun modelsRoot(): File = File(context.filesDir, "piper").apply { mkdirs() }

    /** Model folder = jisme tokens.txt + koi bhi .onnx ho (int8 naam alag ho sakta hai). */
    private fun modelDir(voice: Voice): String? {
        val root = File(modelsRoot(), voice.dirName)
        if (!root.exists()) return null

        val candidates = root.walkTopDown()
            .filter { it.isDirectory }
            .filter { dir ->
                File(dir, "tokens.txt").exists() &&
                    (dir.listFiles()?.any { it.isFile && it.name.endsWith(".onnx") } == true)
            }
            .toList()

        return candidates.minByOrNull { it.absolutePath.length }?.absolutePath
    }

    private fun onnxFile(dir: String): File {
        val folder = File(dir)
        val files = folder.listFiles()?.filter { it.isFile && it.name.endsWith(".onnx") } ?: emptyList()
        return files.firstOrNull { it.name == "model.onnx" }
            ?: files.firstOrNull { it.name.contains("model") }
            ?: files.first()
    }

    private fun espeakDir(dir: String): String {
        val root = File(dir)
        val direct = File(root, "espeak-ng-data")
        if (direct.exists()) return direct.absolutePath
        return root.walkTopDown().firstOrNull { it.isDirectory && it.name == "espeak-ng-data" }?.absolutePath
            ?: direct.absolutePath
    }

    /**
     * Download + extract — ek hi baar.
     * Resume support: adhoora file ho to Range header se aage se utarta hai.
     * 3 attempts, har attempt ka exact error status me dikhta hai.
     */
    suspend fun download(voice: Voice, onProgress: (Int, String) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (isReady(voice)) {
            onProgress(100, "Voice model already downloaded")
            return@withContext true
        }

        val dlDir = File(File(context.cacheDir, "piper_dl").apply { mkdirs() }, voice.dirName)
        dlDir.mkdirs()
        val archive = File(dlDir, "model.tar.bz2")

        var lastFailure = "Unknown error"
        repeat(3) { attempt ->
            try {
                onProgress(0, if (attempt == 0) "Downloading voice model…" else "Retry ${attempt + 1}/3…")
                val url = if (attempt >= 1 && voice.altUrl != null) voice.altUrl else voice.url
                val ok = fetchTo(archive, url, onProgress)
                if (!ok) {
                    lastFailure = lastError ?: "download failed"
                    return@repeat
                }

                val mb = archive.length() / (1024 * 1024)
                if (archive.length() < 3 * 1024 * 1024) {
                    lastFailure = "File too small (${mb} MB) — download incomplete"
                    archive.delete()
                    return@repeat
                }

                onProgress(97, "Installing voice model…")
                val target = File(modelsRoot(), voice.dirName)
                target.deleteRecursively()
                extract(archive, target)

                if (!isReady(voice)) {
                    lastFailure = "Extract finished but model files missing"
                    return@repeat
                }

                archive.delete()
                lastError = null
                onProgress(100, "Voice ready (offline, ${modelSizeMb(voice)} MB)")
                return@withContext true
            } catch (t: Throwable) {
                lastFailure = t.message ?: t::class.java.simpleName
                lastError = lastFailure
                onProgress(0, "Attempt ${attempt + 1} failed: $lastFailure")
            }
        }

        lastError = lastFailure
        onProgress(0, "Download failed: $lastFailure")
        false
    }

    /** HTTP fetch with resume. */
    private fun fetchTo(archive: File, url: String, onProgress: (Int, String) -> Unit): Boolean {
        val existing = if (archive.exists()) archive.length() else 0L

        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "Krishna/1.0 (Android)")
            .header("Accept", "application/octet-stream")
        if (existing > 0) builder.header("Range", "bytes=$existing-")

        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                lastError = "HTTP ${response.code} from model host"
                return false
            }

            val body = response.body
            if (body == null) {
                lastError = "Empty response body"
                return false
            }

            val append = response.code == 206 && existing > 0
            val total = body.contentLength() + if (append) existing else 0L
            if (append) {
                // adhoora file aage se
            } else if (archive.exists()) {
                archive.delete()
            }

            body.byteStream().use { input ->
                FileOutputStream(archive, append).use { output ->
                    val buffer = ByteArray(128 * 1024)
                    var written = if (append) existing else 0L
                    var lastPercent = -1

                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read

                        if (total > 0) {
                            val percent = (written * 100 / total).toInt().coerceIn(0, 99)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                val mb = written / (1024 * 1024)
                                onProgress(percent, "Downloading voice $percent% · ${mb} MB")
                            }
                        }
                    }
                    output.flush()
                }
            }
            return true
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
                        model = onnxFile(dir).absolutePath,
                        tokens = File(dir, "tokens.txt").absolutePath,
                        dataDir = espeakDir(dir)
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
