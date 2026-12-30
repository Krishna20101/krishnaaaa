package com.krishna.assistant.update

import com.krishna.assistant.BuildConfig
import com.krishna.assistant.ai.GeminiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** GitHub Release se naya APK check karta hai — koi store nahi chahiye. */
object UpdateChecker {

    data class Info(val tag: String, val url: String)

    private const val REPO = "Krishna20101/krishnaaaa"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkForUpdate(): Info? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$REPO/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Krishna-App")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = JSONObject(response.body?.string().orEmpty())
                val tag = body.optString("tag_name", "")
                val url = body.optString("html_url", "")
                if (tag.isBlank() || url.isBlank()) return@withContext null

                if (isNewer(tag, BuildConfig.VERSION_NAME)) Info(tag, url) else null
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun isNewer(remoteTag: String, current: String): Boolean {
        val remote = remoteTag.trimStart('v', 'V').split('.').mapNotNull { it.toIntOrNull() }
        val local = current.trimStart('v', 'V').split('.').mapNotNull { it.toIntOrNull() }
        if (remote.isEmpty() || local.isEmpty()) return false

        val size = maxOf(remote.size, local.size)
        for (i in 0 until size) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
