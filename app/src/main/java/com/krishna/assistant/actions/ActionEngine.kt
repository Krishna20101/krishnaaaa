package com.krishna.assistant.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.Settings
import com.krishna.assistant.data.AppFlags
import com.krishna.assistant.memory.MemoryStore
import com.krishna.assistant.memory.NotesStore
import com.krishna.assistant.reminders.ReminderScheduler
import com.krishna.assistant.permission.PermissionHelper
import com.krishna.assistant.service.KrishnaAccessibilityService
import com.krishna.assistant.service.KrishnaNotificationService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Krishna ke HAATH ka dimaag.
 *
 * Pehle yahan local rules se command samajhne ki koshish hoti hai (fast, 0 token, offline).
 * Match na ho to text AI ke paas jata hai.
 */
class ActionEngine(
    private val context: Context,
    private val memory: MemoryStore,
    private val notes: NotesStore,
    private val reminders: ReminderScheduler,
    private val flags: AppFlags
) {

    data class Outcome(val speech: String, val success: Boolean = true)

    fun tryHandle(raw: String): Outcome? {
        val original = raw.trim()
        if (original.isEmpty()) return null
        val t = original.lowercase(Locale.ROOT)

        // ---------- Help ----------
        if (t.hasAny("kya kar sakta", "kya kar sakte", "kya kya kar", "help", "madad", "commands")) {
            return Outcome(
                "Boss, main apps khol sakta hoon, torch aur volume control kar sakta hoon, " +
                    "call laga sakta hoon, WhatsApp par message likh sakta hoon, alarm laga sakta hoon, " +
                    "screenshot le sakta hoon, notifications aur screen padh sakta hoon, aur baatein yaad rakh sakta hoon."
            )
        }

        // ---------- Memory ----------
        if (t.hasAny("yaad rakho", "yaad rakhna", "note kar lo", "remember")) {
            val fact = stripWords(original, "yaad", "rakho", "rakhna", "note", "kar", "lo", "remember", "please", "boss")
            if (fact.isBlank()) return Outcome("Kya yaad rakhna hai Boss?")
            memory.addFact(fact)
            memory.log("memory add: $fact")
            return Outcome("Yaad rakh liya: $fact")
        }

        if (t.hasAny("kya yaad hai", "kya yad hai", "memory batao", "kya remember")) {
            val facts = memory.facts()
            if (facts.isEmpty()) return Outcome("Abhi kuch yaad nahi hai Boss.")
            return Outcome("Mujhe ye yaad hai: " + facts.takeLast(6).joinToString(". "))
        }

        if (t.hasAny("bhool jao", "sab bhool", "memory mitao", "forget all")) {
            memory.forgetAll()
            return Outcome("Theek hai Boss, sab bhool gaya.")
        }

        // ---------- Notes ----------
        if (t.hasAny("note") && t.hasAny("clear", "mitao", "delete", "hatao")) {
            notes.clear()
            return Outcome("Saare notes mita diye.")
        }

        if (t.hasAny("note") && t.hasAny("likho", "add", "save", "rakho")) {
            val content = stripWords(
                original, "note", "notes", "likho", "likh", "add", "save", "rakho",
                "karo", "kar", "please", "boss"
            )
            if (content.isBlank()) return Outcome("Kya note karna hai?")
            notes.add(content)
            return Outcome("Note kar liya: $content")
        }

        if (t.hasAny("note") && t.hasAny("dikhao", "batao", "sunao", "list", "kya hai")) {
            val list = notes.list()
            if (list.isEmpty()) return Outcome("Koi note nahi hai Boss.")
            val clean = list.take(5).joinToString(". ") { line ->
                line.substringAfter("] ", line)
            }
            return Outcome("Aapke notes: $clean")
        }

        // ---------- Reminders ----------
        if (t.hasAny("reminder") && t.hasAny("clear", "mitao", "delete", "hatao", "cancel")) {
            reminders.clearAll()
            return Outcome("Saare reminder hata diye.")
        }

        if (t.hasAny("reminder") && t.hasAny("dikhao", "batao", "list", "kya hai")) {
            return Outcome(reminders.prettyList())
        }

        if (t.hasAny("yaad dila", "yaad dilana", "remind", "reminder")) {
            val delay = parseDelayMillis(t) ?: (10 * 60 * 1000L)
            val message = original
                .replace(
                    Regex(
                        """(\d+)\s*(second|sec|minute|min|mins|hour|hr|ghante|ghanta)""",
                        RegexOption.IGNORE_CASE
                    ),
                    " "
                )
                .let {
                    stripWords(
                        it, "yaad", "dilana", "dila", "do", "remind", "reminder", "karo", "kar",
                        "mujhe", "baad", "me", "ke", "liye", "please", "boss", "ek", "par", "ko"
                    )
                }
                .ifBlank { "Krishna reminder" }

            val reminder = reminders.schedule(message, delay)
            val at = SimpleDateFormat("h:mm a", Locale.US).format(Date(reminder.atMillis))
            memory.log("reminder @ $at: $message")
            return Outcome("Theek hai Boss, $at par yaad dila dunga: $message")
        }

        // ---------- Briefing ----------
        if (t.hasAny("briefing", "aaj ka update", "aaj kya hai", "report do", "summary do")) {
            val time = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            val battery = DeviceControls.batteryPercent(context)
            val notesCount = notes.count()
            val notesPart = if (notesCount == 0) "koi note nahi" else "$notesCount note"
            val notes2 = KrishnaNotificationService.snapshot().take(2).joinToString(". ") {
                "${it.app} par ${it.title}"
            }
            val extra = if (notes2.isBlank()) "" else " Naye notifications: $notes2."
            return Outcome(
                "Boss, abhi $time hai. Battery $battery% hai. Notes me $notesPart hain. " +
                    reminders.prettyList() + extra
            )
        }

        // ---------- Torch ----------
        if (t.hasAny("torch", "flashlight", "टॉर्च", "light on")) {
            val wantOff = t.hasAny("band", "off", "bujha", "बंद")
            val result = DeviceControls.setTorch(context, !wantOff)
            return when (result) {
                null -> Outcome("Torch is phone par available nahi hai.", success = false)
                true -> {
                    memory.log("torch on")
                    Outcome("Torch on kar diya Boss.")
                }
                false -> {
                    memory.log("torch off")
                    Outcome("Torch band kar diya.")
                }
            }
        }

        // ---------- Volume ----------
        if (t.hasAny("volume", "awaaz", "sound", "आवाज़")) {
            val muted = when {
                t.hasAny("mute", "chup", "silent") -> {
                    DeviceControls.mute(context); true
                }
                t.hasAny("unmute", "chalu") -> {
                    DeviceControls.unmute(context); false
                }
                t.hasAny("kam", "dheere", "down", "ghata") -> {
                    DeviceControls.volume(context, up = false); false
                }
                t.hasAny("badha", "tez", "up", "zyada") -> {
                    DeviceControls.volume(context, up = true); false
                }
                else -> false
            }
            memory.log(if (muted) "volume mute" else "volume change")
            return Outcome(
                if (muted) "Volume mute kar diya."
                else "Volume ab ${DeviceControls.volumePercent(context)}% hai."
            )
        }

        // ---------- Brightness ----------
        if (t.hasAny("brightness", "screen light", "चमक")) {
            if (!PermissionHelper.canWriteSettings(context)) {
                PermissionHelper.openWriteSettings(context)
                return Outcome(
                    "Brightness badalne ke liye 'Modify system settings' permission chahiye — " +
                        "maine settings khol di hai, ON kar do.",
                    success = false
                )
            }
            val percent = when {
                t.hasAny("full", "pura") -> 100
                t.hasAny("kam", "dheere", "down") -> 25
                t.hasAny("badha", "tez", "up") -> 85
                else -> 60
            }
            val ok = DeviceControls.setBrightness(context, percent)
            memory.log("brightness $percent%")
            return Outcome(if (ok) "Brightness $percent% kar di." else "Brightness nahi badal paya.")
        }

        // ---------- Small info ----------
        if (t.hasAny("time kya", "kitne baje", "samay", "टाइम")) {
            val now = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            return Outcome("Abhi $now baje hain Boss.")
        }
        if (t.hasAny("date", "tareekh", "aaj ka din")) {
            val today = SimpleDateFormat("EEEE, d MMMM", Locale.US).format(Date())
            return Outcome("Aaj $today hai.")
        }
        if (t.hasAny("battery", "charge kitna")) {
            val percent = DeviceControls.batteryPercent(context)
            return Outcome("Battery $percent% hai Boss.")
        }
        if (t.hasAny("volume kitna", "volume batao")) {
            return Outcome("Volume ${DeviceControls.volumePercent(context)}% par hai.")
        }

        // ---------- Accessibility actions ----------
        val service = KrishnaAccessibilityService.instance

        if (t.hasAny("screenshot", "स्क्रीनशॉट")) {
            requireAccessibility()?.let { return it }
            val ok = service?.takeScreenshot() ?: false
            memory.log("screenshot: $ok")
            return Outcome(
                if (ok) "Screenshot le liya Boss."
                else "Screenshot ke liye Android 11 ya upar chahiye, ya accessibility ON karo.",
                success = ok
            )
        }

        if (t.hasAny("screen lock", "phone lock", "lock kar")) {
            requireAccessibility()?.let { return it }
            val ok = service?.lockScreen() ?: false
            memory.log("lock screen: $ok")
            return Outcome(if (ok) "Lock kar diya." else "Lock is Android version par support nahi.", success = ok)
        }

        if (t.hasAny("home screen", "home par jao", "ghar jao", "home ja")) {
            requireAccessibility()?.let { return it }
            val ok = service?.goHome() ?: false
            return Outcome(if (ok) "Home screen par aa gaya." else "Home nahi ja paya.", success = ok)
        }

        if (t.hasAny("peeche jao", "back jao", "wapas jao", "go back")) {
            requireAccessibility()?.let { return it }
            val ok = service?.goBack() ?: false
            return Outcome(if (ok) "Peeche aa gaya." else "Back nahi gaya.", success = ok)
        }

        if (t.hasAny("recent apps", "recent khol", "purane apps")) {
            requireAccessibility()?.let { return it }
            val ok = service?.openRecents() ?: false
            return Outcome(if (ok) "Recent apps khol diye." else "Recent apps nahi khule.", success = ok)
        }

        if (t.hasAny("notification panel", "notification shade", "notification khol", "shade khol")) {
            requireAccessibility()?.let { return it }
            val ok = service?.openNotificationShade() ?: false
            return Outcome(
                if (ok) "Notification panel khol diya."
                else "Is Android version par support nahi, ya accessibility OFF hai.",
                success = ok
            )
        }

        // ---------- Notifications padhna ----------
        if (t.hasAny("notification") && t.hasAny("kya aaya", "padho", "batao", "sunao", "kya hai", "check")) {
            if (!PermissionHelper.isNotificationAccessOn(context)) {
                PermissionHelper.openNotificationAccessSettings(context)
                return Outcome(
                    "Notifications padhne ke liye 'Notification access' ON karna hoga — settings khol di hai.",
                    success = false
                )
            }
            val notes = KrishnaNotificationService.snapshot()
            if (notes.isEmpty()) return Outcome("Abhi koi naya notification nahi hai Boss.")

            val summary = notes.take(3).joinToString(". ") {
                "${it.app} par ${it.title} ka message: ${it.text}"
            }
            return Outcome("Boss, $summary")
        }

        // ---------- Screen padhna ----------
        if (t.hasAny("screen par kya", "screen padho", "screen par kya likha", "kya likha hai")) {
            requireAccessibility()?.let { return it }
            val lines = service?.currentScreenText() ?: emptyList()
            if (lines.isEmpty()) return Outcome("Screen par kuch padhne layak nahi mila.")
            return Outcome("Screen par likha hai: " + lines.take(6).joinToString(". "))
        }

        // ---------- Button dabana ----------
        if (t.hasAny("dabao", "click karo", "tap karo", "button dabao")) {
            requireAccessibility()?.let { return it }
            val target = stripWords(
                original, "dabao", "click", "karo", "kar", "tap", "button", "par", "pe",
                "ko", "please", "boss"
            )
            if (target.isBlank()) return Outcome("Kaunsa button dabaun?")
            val ok = service?.clickByText(target) ?: false
            memory.log("click '$target': $ok")
            return Outcome(
                if (ok) "'$target' dab gaya."
                else "Screen par '$target' nahi mila.",
                success = ok
            )
        }

        // ---------- Type karna ----------
        if (t.hasAny("likho", "type karo", "type kar")) {
            requireAccessibility()?.let { return it }
            val content = stripWords(original, "likho", "type", "karo", "kar", "please", "boss")
            if (content.isBlank()) return Outcome("Kya likhun?")
            val ok = service?.typeIntoFocusedField(content) ?: false
            memory.log("type: $ok")
            return Outcome(if (ok) "Lik diya." else "Koi text field focused nahi hai.", success = ok)
        }

        // ---------- Alarm ----------
        if (t.hasAny("alarm", "अलार्म", "uthana", "jagana")) {
            val match = Regex("""(\d{1,2})(?::(\d{1,2}))?""").find(t)
            val hour = match?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: return Outcome("Kitne baje ka alarm lagau? Bolo '7 baje ka alarm'.")
            val minute = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
            val isPm = t.hasAny("pm", "shaam", "raat", "evening")
            val finalHour = if (isPm && hour in 1..11) hour + 12 else hour

            val ok = try {
                val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, finalHour)
                    putExtra(AlarmClock.EXTRA_MINUTES, minute)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    putExtra(AlarmClock.EXTRA_MESSAGE, "Krishna alarm")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } catch (t2: Throwable) {
                false
            }
            memory.log("alarm $finalHour:$minute")
            return Outcome(
                if (ok) "Alarm set kar diya $finalHour:${minute.toString().padStart(2, '0')} ka."
                else "Alarm app nahi mila.",
                success = ok
            )
        }

        // ---------- WhatsApp message ----------
        if (t.hasAny("whatsapp", "व्हाट्सएप") && t.hasAny("message", "msg", "bhejo", "bhej", "likho")) {
            return sendWhatsApp(original, t)
        }

        // ---------- Call ----------
        if (t.hasAny("call", "phone karo", "milao")) {
            return makeCall(original, t)
        }

        // ---------- Open app ----------
        if (t.hasAny("khol", "open", "chala", "chalu", "start", "launch")) {
            val query = stripWords(
                original, "kholo", "khol", "open", "karo", "kar", "chala", "chalao", "chalu",
                "start", "launch", "app", "please", "boss", "krishna", "zara", "abhi", "do", "de",
                "par", "pe", "me", "mein"
            )
            if (query.isBlank()) return Outcome("Kaunsa app kholu?")

            val found = AppRegistry.openByQuery(context, query)
            if (found == null) {
                return Outcome("'$query' naam ka app nahi mila Boss.")
            }
            val opened = AppRegistry.launch(context, found.second)
            memory.log("open ${found.first}")
            return Outcome(
                if (opened) "${found.first} khol diya." else "${found.first} khul nahi paya.",
                success = opened
            )
        }

        return null
    }

    // ---------- Helpers ----------

    private fun sendWhatsApp(original: String, lower: String): Outcome {
        val contact = Regex("""whatsapp\s+(?:par|pe)\s+(.+?)\s+ko""")
            .find(lower)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""(.+?)\s+ko\s+whatsapp""").find(lower)?.groupValues?.getOrNull(1)?.trim()

        val message = Regex("""(?:ki|that|kehna|bolna|likho)\s+(.+)$""")
            .find(original)?.groupValues?.getOrNull(1)?.trim()

        if (contact.isNullOrBlank() || message.isNullOrBlank()) {
            return Outcome(
                "Boss, aise bolo: WhatsApp par Rahul ko message bhejo ki kal milte hain.",
                success = false
            )
        }

        val number = Contacts.findNumber(context, contact)
        if (number.isNullOrBlank()) {
            if (!Contacts.hasPermission(context)) {
                return Outcome(
                    "Contacts ki permission nahi hai — Setup me ON karo, phir bolo.",
                    success = false
                )
            }
            return Outcome("'$contact' contacts me nahi mila.", success = false)
        }

        val digits = number.filter { it.isDigit() }
        val intl = if (digits.length == 10) "91$digits" else digits
        val encoded = Uri.encode(message)

        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$intl?text=$encoded"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            memory.log("whatsapp -> $contact")

            if (flags.autoSendWhatsApp) {
                Handler(Looper.getMainLooper()).postDelayed({ autoClickSend() }, 3500)
                Outcome("$contact ka WhatsApp khol ke message bhej raha hoon.")
            } else {
                Outcome("$contact ka WhatsApp khol diya, message likha hua hai — bas send dabao.")
            }
        } catch (t: Throwable) {
            Outcome("WhatsApp khol nahi paya.", success = false)
        }
    }

    private fun makeCall(original: String, lower: String): Outcome {
        val digits = lower.filter { it.isDigit() }

        val number: String? = if (digits.length >= 7) {
            digits
        } else {
            val name = stripWords(
                lower, "call", "karo", "kar", "ko", "do", "lagao", "laga", "phone", "milao",
                "please", "boss", "par", "pe"
            )
            if (name.isBlank()) null else Contacts.findNumber(context, name)
        }

        if (number.isNullOrBlank()) {
            return Outcome(
                "Kisko call karu? Naam batao, ya Setup me Contacts ki permission ON karo.",
                success = false
            )
        }

        return try {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            memory.log("call -> $number")
            Outcome("Dialer me $number laga diya — call dabao.")
        } catch (t: Throwable) {
            Outcome("Dialer nahi khula.", success = false)
        }
    }

    private fun requireAccessibility(): Outcome? =
        if (!KrishnaAccessibilityService.isRunning) {
            Outcome(
                "Boss, pehle Setup tab me Accessibility ON karo, tabhi ye kaam kar payenge.",
                success = false
            )
        } else null

    private fun stripWords(text: String, vararg words: String): String {
        var out = text
        words.forEach { word ->
            out = out.replace(Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE), " ")
        }
        return out.replace(Regex("[,\\.!?।]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }


    /** "10 minute baad" → millis */
    private fun parseDelayMillis(text: String): Long? {
        val unit = Regex("""(\d+)\s*(second|sec|minute|min|mins|hour|hr|ghante|ghanta)""", RegexOption.IGNORE_CASE)
            .find(text) ?: return null
        val amount = unit.groupValues.getOrNull(1)?.toLongOrNull() ?: return null
        val kind = unit.groupValues.getOrNull(2)?.lowercase(Locale.ROOT).orEmpty()
        return when {
            kind.startsWith("sec") -> amount * 1000L
            kind.startsWith("min") -> amount * 60_000L
            else -> amount * 3_600_000L
        }
    }

    /** WhatsApp ka send button — multi-strategy (id → text → hindi). */
    private fun autoClickSend(): Boolean {
        val service = KrishnaAccessibilityService.instance ?: return false
        if (service.clickByViewId("send")) return true
        if (service.clickByText("Send")) return true
        if (service.clickByText("\u092d\u0947\u091c\u0947\u0902")) return true
        if (service.clickByText("Send ")) return true
        return false
    }

    private fun String.hasAny(vararg keys: String): Boolean =
        keys.any { this.contains(it, ignoreCase = true) }
}
