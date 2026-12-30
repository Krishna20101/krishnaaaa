package com.krishna.assistant.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "krishna_settings")

/**
 * Voice engine options — settings screen se tick hota hai, wahi chalta hai.
 * Default: EDGE_MALE (user ne bola "default male").
 */
enum class EngineId(
    val title: String,
    val subtitle: String,
    val online: Boolean,
    val ready: Boolean = true
) {
    EDGE_MALE("Male · Madhur", "Neural · online · free", true),
    EDGE_FEMALE("Female · Swara", "Neural · online · free", true),
    ANDROID("Phone TTS", "Offline · instant fallback", false),
    PIPER_MALE("Piper male (offline)", "On-device model · Phase 2 me download", false, ready = false),
    PIPER_FEMALE("Piper female (offline)", "On-device model · Phase 2 me download", false, ready = false);

    companion object {
        fun from(raw: String?): EngineId = entries.firstOrNull { it.name == raw } ?: EDGE_MALE
    }
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val ENGINE = stringPreferencesKey("engine")
        val RATE = floatPreferencesKey("rate_percent")
        val ADAPTION_MODEL = stringPreferencesKey("adaption_model")
    }

    val engine: Flow<EngineId> = context.dataStore.data.map { EngineId.from(it[Keys.ENGINE]) }

    val ratePercent: Flow<Int> = context.dataStore.data.map { (it[Keys.RATE] ?: 0f).toInt() }

    suspend fun setEngine(id: EngineId) {
        context.dataStore.edit { it[Keys.ENGINE] = id.name }
    }

    val adaptionModel: Flow<String> = context.dataStore.data.map {
        it[Keys.ADAPTION_MODEL] ?: "glm-5.3-flash"
    }

    suspend fun setAdaptionModel(model: String) {
        context.dataStore.edit { it[Keys.ADAPTION_MODEL] = model }
    }

    suspend fun setRate(percent: Int) {
        context.dataStore.edit { it[Keys.RATE] = percent.toFloat() }
    }
}
