package com.krishna.assistant.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * API keys ka tijori.
 *
 * - Keys APK ke andar kabhi nahi hoti (no hardcoding, no BuildConfig)
 * - Android Keystore me AES-256 key banti hai (hardware-backed jahan available)
 * - Har value AES/GCM se encrypt hoti hai → SharedPreferences me sirf ciphertext
 *
 * Root/backup se bhi key nikalna mushkil hota hai.
 */
class KeyVault(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("krishna_vault", Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun put(name: String, value: String) {
        if (value.isBlank()) {
            clear(name)
            return
        }
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))

            val packed = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, packed, 0, iv.size)
            System.arraycopy(encrypted, 0, packed, iv.size, encrypted.size)

            prefs.edit()
                .putString(name, Base64.encodeToString(packed, Base64.NO_WRAP))
                .apply()
        } catch (t: Throwable) {
            prefs.edit().remove(name).apply()
        }
    }

    fun get(name: String): String {
        val packedRaw = prefs.getString(name, null) ?: return ""
        return try {
            val packed = Base64.decode(packedRaw, Base64.NO_WRAP)
            val iv = packed.copyOfRange(0, IV_LENGTH)
            val encrypted = packed.copyOfRange(IV_LENGTH, packed.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (t: Throwable) {
            ""
        }
    }

    fun has(name: String): Boolean = get(name).isNotBlank()

    fun clear(name: String) {
        prefs.edit().remove(name).apply()
    }

    /** Settings me dikhane ke liye masked form. */
    fun masked(name: String): String {
        val value = get(name)
        if (value.isBlank()) return ""
        return if (value.length <= 8) "••••" else value.take(4) + "••••" + value.takeLast(4)
    }

    companion object {
        const val ADAPTION = "key_adaption"
        const val GEMINI = "key_gemini"
        const val MERCURY = "key_mercury"
        const val GROQ = "key_groq"
        const val OPENAI = "key_openai"

        val ALL = listOf(ADAPTION, GEMINI, MERCURY, GROQ, OPENAI)

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "krishna_master_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
    }
}
