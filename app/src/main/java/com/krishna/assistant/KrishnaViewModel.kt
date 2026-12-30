package com.krishna.assistant

import android.app.Application
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.assistant.actions.ActionEngine
import com.krishna.assistant.ai.AiRouter
import com.krishna.assistant.ai.CommandPlanner
import com.krishna.assistant.ai.ChatMessage
import com.krishna.assistant.ai.KrishnaPersona
import com.krishna.assistant.data.AppFlags
import com.krishna.assistant.data.EngineId
import com.krishna.assistant.data.SettingsStore
import com.krishna.assistant.memory.MemoryStore
import com.krishna.assistant.memory.NotesStore
import com.krishna.assistant.reminders.ReminderScheduler
import com.krishna.assistant.service.KrishnaAccessibilityService
import com.krishna.assistant.service.KrishnaBubbleService
import com.krishna.assistant.service.KrishnaStatusService
import com.krishna.assistant.util.Translit
import com.krishna.assistant.update.UpdateChecker
import com.krishna.assistant.security.KeyVault
import com.krishna.assistant.tts.SpeakCallbacks
import com.krishna.assistant.tts.PiperTtsEngine
import com.krishna.assistant.tts.TtsManager
import com.krishna.assistant.voice.SpeechRecognizerManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Krishna ka dimaag — pura loop yahan:
 *   mic → text → (local action | AI) → reply → awaaz → phir mic
 */
class KrishnaViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = SettingsStore(app)
    private val vault = KeyVault(app)
    private val tts = TtsManager(app)
    private var adaptionModelValue: String = com.krishna.assistant.ai.AdaptionProvider.DEFAULT_MODEL
    private val router = AiRouter(vault) { adaptionModelValue }
    private val planner = CommandPlanner(router)
    private val stt = SpeechRecognizerManager(app)
    private val memory = MemoryStore(app)
    private val notes = NotesStore(app)
    private val reminders = ReminderScheduler(app)
    private val flags = AppFlags(app)
    private val actions = ActionEngine(app, memory, notes, reminders, flags)

    // ---------- state ----------
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _status = MutableStateFlow("Ready")
    val status = _status.asStateFlow()

    private val _listening = MutableStateFlow(false)
    val listening = _listening.asStateFlow()

    private val _speaking = MutableStateFlow(false)
    val speaking = _speaking.asStateFlow()

    private val _thinking = MutableStateFlow(false)
    val thinking = _thinking.asStateFlow()

    private val _partial = MutableStateFlow("")
    val partial = _partial.asStateFlow()

    private val _provider = MutableStateFlow("")
    val provider = _provider.asStateFlow()

    private val _alwaysListening = MutableStateFlow(false)
    val alwaysListening = _alwaysListening.asStateFlow()

    private val _engine = MutableStateFlow(EngineId.EDGE_MALE)
    val engine = _engine.asStateFlow()

    private val _rate = MutableStateFlow(0)
    val rate = _rate.asStateFlow()

    private val _keys = MutableStateFlow<Map<String, String>>(emptyMap())
    val keys = _keys.asStateFlow()

    private val _audit = MutableStateFlow<List<String>>(emptyList())
    val audit = _audit.asStateFlow()

    private val _autoSend = MutableStateFlow(false)
    val autoSend = _autoSend.asStateFlow()

    private val _bubbleOn = MutableStateFlow(false)
    val bubbleOn = _bubbleOn.asStateFlow()

    private val _piperStatus = MutableStateFlow("")
    val piperStatus = _piperStatus.asStateFlow()

    private val _adaptionModel = MutableStateFlow(com.krishna.assistant.ai.AdaptionProvider.DEFAULT_MODEL)
    val adaptionModel = _adaptionModel.asStateFlow()

    private var awaitCommand = false
    private var rateValue = 0
    private var restartJob: Job? = null

    init {
        viewModelScope.launch {
            prefs.engine.collect {
                _engine.value = it
                tts.engineId = it
                when (it) {
                    EngineId.PIPER_MALE -> preparePiper(PiperTtsEngine.Voice.MALE)
                    EngineId.PIPER_FEMALE -> preparePiper(PiperTtsEngine.Voice.FEMALE)
                    else -> Unit
                }
            }
        }
        viewModelScope.launch {
            prefs.ratePercent.collect {
                _rate.value = it
                rateValue = it
            }
        }
        viewModelScope.launch {
            prefs.adaptionModel.collect {
                adaptionModelValue = it
                _adaptionModel.value = it
            }
        }
        refreshKeys()
        refreshAudit()
        _autoSend.value = flags.autoSendWhatsApp
        _bubbleOn.value = flags.bubble
        syncBubble()
        wireSpeech()
        checkUpdates()
        viewModelScope.launch {
            combine(_listening, _thinking, _speaking) { _, _, _ -> Unit }.collect { syncBubble() }
        }
    }

    // ---------- keys / audit ----------

    fun refreshKeys() {
        _keys.value = KeyVault.ALL.associateWith { vault.masked(it) }
    }

    fun refreshAudit() {
        _audit.value = memory.audit()
    }

    fun saveKey(keyName: String, value: String) {
        vault.put(keyName, value)
        refreshKeys()
        _status.value = if (value.isBlank()) "Key removed" else "Key saved"
    }

    fun setEngine(id: EngineId) {
        viewModelScope.launch { prefs.setEngine(id) }
    }

    fun setRate(percent: Int) {
        viewModelScope.launch { prefs.setRate(percent) }
    }

    /** Piper voice model — ek baar download, phir hamesha offline. */
    private fun preparePiper(voice: PiperTtsEngine.Voice) {
        if (tts.piperReady(voice)) {
            _status.value = "Offline voice ready (${tts.piperSizeMb(voice)} MB on device)"
            _piperStatus.value = "Ready · ${tts.piperSizeMb(voice)} MB on device"
            return
        }
        viewModelScope.launch {
            _status.value = "Preparing offline voice…"
            _piperStatus.value = "Starting download…"
            val ok = try {
                tts.preparePiper(voice) { _, msg ->
                    _status.value = msg
                    _piperStatus.value = msg
                }
            } catch (t: Throwable) {
                _piperStatus.value = "Error: ${t.message ?: "unknown"}"
                false
            }

            if (ok) {
                _status.value = "Offline voice ready (${tts.piperSizeMb(voice)} MB)"
                _piperStatus.value = "Ready · ${tts.piperSizeMb(voice)} MB on device"
                memory.log("piper ready ${voice.name}")
            } else {
                val reason = tts.piperLastError().ifBlank { "unknown error" }
                _status.value = "Offline voice failed — phone voice used"
                _piperStatus.value = "Failed: $reason"
                memory.log("piper fail: $reason")
                refreshAudit()
            }
        }
    }

    fun retryPiperDownload() {
        when (_engine.value) {
            EngineId.PIPER_MALE -> preparePiper(PiperTtsEngine.Voice.MALE)
            EngineId.PIPER_FEMALE -> preparePiper(PiperTtsEngine.Voice.FEMALE)
            else -> _status.value = "Select a Piper voice in Settings first"
        }
    }

    /** Bubble ka rang: listening / thinking / speaking / idle */
    private fun syncBubble() {
        if (!flags.bubble) return
        val state = when {
            _speaking.value -> KrishnaBubbleService.STATE_SPEAKING
            _thinking.value -> KrishnaBubbleService.STATE_THINKING
            _listening.value -> KrishnaBubbleService.STATE_LISTENING
            else -> KrishnaBubbleService.STATE_IDLE
        }
        KrishnaBubbleService.setState(getApplication(), state)
    }

    fun toggleBubble() {
        val next = !_bubbleOn.value
        _bubbleOn.value = next
        flags.bubble = next

        if (next) {
            if (KrishnaBubbleService.canDraw(getApplication())) {
                KrishnaBubbleService.show(getApplication())
                _status.value = "Floating bubble ON"
            } else {
                _status.value = "Allow 'Display over other apps' first"
                _bubbleOn.value = false
                flags.bubble = false
            }
        } else {
            KrishnaBubbleService.hide(getApplication())
            _status.value = "Floating bubble OFF"
        }
    }

    fun setAdaptionModel(model: String) {
        adaptionModelValue = model
        _adaptionModel.value = model
        viewModelScope.launch { prefs.setAdaptionModel(model) }
        _status.value = "AI model: $model"
    }

    fun toggleAutoSend() {
        val next = !_autoSend.value
        _autoSend.value = next
        flags.autoSendWhatsApp = next
        _status.value = if (next) "WhatsApp auto-send ON" else "WhatsApp auto-send OFF"
    }

    private fun checkUpdates() {
        if (!flags.updateCheck) return
        viewModelScope.launch {
            val info = UpdateChecker.checkForUpdate() ?: return@launch
            _messages.value = _messages.value + ChatMessage(
                "assistant",
                "Naya update aa gaya hai Boss (${info.tag}). Yahan se download karo: ${info.url}"
            )
            _status.value = "Update available ${info.tag}"
        }
    }

    // ---------- voice ----------

    private fun wireSpeech() {
        stt.onPartial = { text -> _partial.value = text }

        stt.onResult = { text ->
            _listening.value = false
            _partial.value = ""
            handleRecognized(text)
        }

        stt.onError = { code ->
            _listening.value = false
            _partial.value = ""
            when (code) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    _status.value = "I did not catch that"
                    restartIfAlwaysListening()
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    _status.value = "Microphone permission needed"

                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    _status.value = "Mic busy — try again"
                    restartIfAlwaysListening(800)
                }

                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    _status.value = "Internet needed for speech"

                else -> {
                    _status.value = "Mic error ($code)"
                    restartIfAlwaysListening(1000)
                }
            }
        }
    }

    fun startListening() {
        restartJob?.cancel()
        awaitCommand = true
        _partial.value = ""
        _listening.value = true
        _status.value = "Listening…"
        stt.start()
    }

    fun stopListening() {
        stt.cancel()
        _listening.value = false
        _partial.value = ""
        awaitCommand = false
        _status.value = "Ready"
    }

    fun toggleMic() {
        if (_listening.value) stopListening() else startListening()
    }

    fun toggleAlwaysListening() {
        val next = !_alwaysListening.value
        _alwaysListening.value = next
        if (next) {
            awaitCommand = false
            KrishnaStatusService.start(getApplication())
            startAlwaysListeningLoop()
        } else {
            restartJob?.cancel()
            stt.cancel()
            KrishnaStatusService.stop(getApplication())
            _listening.value = false
            _status.value = "Ready"
        }
    }

    private fun startAlwaysListeningLoop() {
        if (!_alwaysListening.value || _speaking.value || _thinking.value) return
        awaitCommand = false
        _listening.value = true
        _status.value = "Listening… say \"Krishna\""
        stt.start()
    }

    private fun restartIfAlwaysListening(delayMs: Long = 500) {
        if (!_alwaysListening.value) return
        restartJob?.cancel()
        restartJob = viewModelScope.launch {
            delay(delayMs)
            startAlwaysListeningLoop()
        }
    }

    private fun handleRecognized(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) {
            restartIfAlwaysListening()
            return
        }

        val hasWake = WAKE_WORDS.any { text.contains(it, ignoreCase = true) }

        if (!awaitCommand && !hasWake) {
            restartIfAlwaysListening()
            return
        }

        val command = stripWake(text)

        if (command.isBlank()) {
            awaitCommand = true
            speak("Haan Boss?")
            return
        }

        awaitCommand = false
        submit(command)
    }

    private fun stripWake(text: String): String {
        var out = text
        WAKE_WORDS.forEach { out = out.replace(it, " ", ignoreCase = true) }
        return out.replace(Regex("\\s+"), " ").trim().trim(',', '.', '-', '!', '?')
    }

    // ---------- main entry ----------

    fun send(text: String) = submit(text)

    fun submit(raw: String) {
        // Devanagari → Hinglish (Latin), warna app/search match hi nahi karta
        val userText = Translit.toLatin(raw.trim())
        if (userText.isEmpty()) return

        _messages.value = _messages.value + ChatMessage("user", userText)

        // 0) Screen samajhna (AI ke saath)
        if (isScreenSummary(userText)) {
            summarizeScreen(userText)
            return
        }

        // 1) AI PLANNER — pehle command samjho, phir actions banao
        if (router.hasAnyKey) {
            viewModelScope.launch {
                _thinking.value = true
                _status.value = "Thinking…"

                val plan = try {
                    planner.plan(userText, _messages.value.dropLast(1))
                } catch (t: Throwable) {
                    null
                }
                _thinking.value = false

                if (plan != null && plan.isNotEmpty() && plan.none { it.action == "chat" }) {
                    _status.value = "Working…"
                    val result = try {
                        actions.runPlan(plan)
                    } catch (t: Throwable) {
                        null
                    }
                    if (result != null && result.speech.isNotBlank()) {
                        _messages.value = _messages.value + ChatMessage("assistant", result.speech)
                        _status.value = if (result.success) "Done ✅" else "Failed"
                        refreshAudit()
                        speak(result.speech)
                        return@launch
                    }
                }

                keywordOrChat(userText)
            }
            return
        }

        keywordOrChat(userText)
    }

    /** Planner fail ho ya AI key na ho to: local rules → AI chat */
    private fun keywordOrChat(userText: String) {
        val outcome = try {
            actions.tryHandle(userText)
        } catch (t: Throwable) {
            null
        }

        if (outcome != null) {
            _messages.value = _messages.value + ChatMessage("assistant", outcome.speech)
            _status.value = if (outcome.success) "Done ✅" else "Failed"
            refreshAudit()
            speak(outcome.speech)
            return
        }

        if (!router.hasAnyKey) {
            val msg = "Boss, ye command samajh nahi aaya aur AI key bhi nahi hai. Settings → AI Keys me Adaption ki key daalo."
            _messages.value = _messages.value + ChatMessage("assistant", msg)
            _status.value = "AI key missing"
            speak(msg)
            return
        }

        _thinking.value = true
        _status.value = "Thinking…"

        viewModelScope.launch {
            val history = _messages.value.dropLast(1)
            val facts = memory.factsForPrompt()
            val system = if (facts.isBlank()) {
                KrishnaPersona.SYSTEM
            } else {
                KrishnaPersona.SYSTEM + "\n\nUSER KE BAARE ME YAAD:\n" + facts
            }

            val result = router.complete(system, history, userText)
            _thinking.value = false

            if (result.ok && result.text != null) {
                _provider.value = result.provider.orEmpty()
                _messages.value = _messages.value + ChatMessage("assistant", result.text)
                speak(result.text)
            } else {
                val err = result.error ?: "Kuch galat ho gaya"
                _messages.value = _messages.value + ChatMessage("assistant", "⚠️ $err")
                _status.value = "AI fail: ${err.take(60)}"
                restartIfAlwaysListening(1200)
            }
        }
    }

    // ---------- speech out ----------

    fun speak(text: String) {
        viewModelScope.launch { speakInternal(text) }
    }

    private suspend fun speakInternal(text: String) {
        if (text.isBlank()) return
        _speaking.value = true
        _status.value = "Speaking…"

        tts.speak(
            text = text,
            ratePercent = rateValue,
            cb = SpeakCallbacks(
                onStart = { _speaking.value = true },
                onDone = {
                    _speaking.value = false
                    _status.value = "Ready"
                    restartIfAlwaysListening(400)
                },
                onError = { err ->
                    _speaking.value = false
                    _status.value = err
                    restartIfAlwaysListening(600)
                },
                onInfo = { msg -> _status.value = msg }
            )
        )
    }

    fun stopAll() {
        restartJob?.cancel()
        stt.cancel()
        tts.stop()
        _listening.value = false
        _speaking.value = false
        _thinking.value = false
        _partial.value = ""
        _status.value = "Ruk gaya"
    }

    /** Kisi app se share kiya text — seedha padh ke sunao. */
    fun readAloud(text: String) {
        if (text.isBlank()) return
        _messages.value = _messages.value + ChatMessage("user", "(shared) " + text.take(160))
        _messages.value = _messages.value + ChatMessage("assistant", "Padh raha hoon…")
        speak(text.take(1200))
    }

    fun clearChat() {
        _messages.value = emptyList()
        _provider.value = ""
    }

    override fun onCleared() {
        restartJob?.cancel()
        stt.cancel()
        tts.release()
        super.onCleared()
    }

    private fun isScreenSummary(text: String): Boolean {
        val t = text.lowercase()
        if (!t.contains("screen")) return false
        return t.contains("samjha") || t.contains("samjho") || t.contains("matlab") ||
            t.contains("explain") || t.contains("kya ho raha") || t.contains("kya chal raha")
    }

    private fun summarizeScreen(userText: String) {
        val lines = try {
            KrishnaAccessibilityService.instance?.currentScreenText(20) ?: emptyList()
        } catch (t: Throwable) {
            emptyList()
        }

        if (lines.isEmpty()) {
            val msg = "Boss, screen ka text nahi padh paya — accessibility ON hai na?"
            _messages.value = _messages.value + ChatMessage("assistant", msg)
            speak(msg)
            return
        }

        if (!router.hasAnyKey) {
            val msg = "Screen par likha hai: " + lines.take(6).joinToString(". ")
            _messages.value = _messages.value + ChatMessage("assistant", msg)
            speak(msg)
            return
        }

        _thinking.value = true
        _status.value = "Screen padh raha hoon…"
        viewModelScope.launch {
            val prompt = buildString {
                append("User ki screen par ye text hai:\n")
                lines.forEach { append("- ").append(it).append("\n") }
                append("\nUser pucha: ").append(userText)
                append("\nHindi me 2-3 line me batao screen par kya ho raha hai.")
            }
            val result = router.complete(KrishnaPersona.SYSTEM, emptyList(), prompt)
            _thinking.value = false

            if (result.ok && result.text != null) {
                _provider.value = result.provider.orEmpty()
                _messages.value = _messages.value + ChatMessage("assistant", result.text)
                speak(result.text)
            } else {
                val msg = "Screen padh liya par AI se jawab nahi mila."
                _messages.value = _messages.value + ChatMessage("assistant", msg)
                speak(msg)
            }
        }
    }

    companion object {
        private val WAKE_WORDS = listOf(
            "hey krishna",
            "hay krishna",
            "ok krishna",
            "o krishna",
            "are krishna",
            "krishna"
        )
    }
}
