package com.krishna.assistant.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.krishna.assistant.service.KrishnaAccessibilityService
import kotlinx.coroutines.delay

/**
 * WhatsApp automation — step by step, har step verify hota hai.
 *
 * Rasta 1 (sabse pakka): contact ka number mila → wa.me deep link → chat seedha khulta hai.
 * Rasta 2: number nahi mila → WhatsApp ke andar search → contact → type → send.
 */
class WhatsAppFlow(private val context: Context) {

    data class Result(val ok: Boolean, val step: String, val message: String)

    suspend fun send(
        contactName: String,
        message: String,
        autoSend: Boolean,
        phoneNumber: String? = null
    ): Result {
        val service = KrishnaAccessibilityService.instance

        return if (!phoneNumber.isNullOrBlank()) {
            deepLinkSend(contactName, message, autoSend, phoneNumber, service)
        } else {
            if (service == null) {
                return Result(false, "start", "Accessibility is off — enable it in Setup.")
            }
            inAppSearchSend(contactName, message, autoSend, service)
        }
    }

    // ---------- Route 1: deep link (most reliable) ----------

    private suspend fun deepLinkSend(
        contactName: String,
        message: String,
        autoSend: Boolean,
        phoneNumber: String,
        service: KrishnaAccessibilityService?
    ): Result {
        val digits = phoneNumber.filter { it.isDigit() }
        val intl = when {
            digits.length == 10 -> "91$digits"
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            else -> digits
        }

        val opened = try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/$intl?text=${Uri.encode(message)}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (t: Throwable) {
            false
        }

        if (!opened) return Result(false, "open", "Could not open WhatsApp.")

        delay(2500)

        if (service == null) {
            return Result(true, "typed", "Chat opened with the message — tap send.")
        }

        // Message chat box me hua ya nahi — check
        val screen = service.currentScreenText(30)
        val typed = screen.any { it.contains(message.take(12), ignoreCase = true) }

        if (!autoSend) {
            return Result(
                true,
                "ready",
                if (typed) "$contactName's chat open — message ready, tap send."
                else "$contactName's chat open — check the message box."
            )
        }

        val sent = retry(3, 700) {
            service.clickByViewId("send") ||
                service.clickByAnyText("Send") ||
                service.clickByAnyText("\u092d\u0947\u091c\u0947\u0902")
        }

        if (!sent) return Result(false, "send", "Chat open, message typed — send button not found.")

        delay(1000)
        return Result(true, "sent", "Message sent to $contactName.")
    }

    // ---------- Route 2: in-app search ----------

    private suspend fun inAppSearchSend(
        contactName: String,
        message: String,
        autoSend: Boolean,
        service: KrishnaAccessibilityService
    ): Result {
        // 1) app kholo
        try {
            context.startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setPackage(WHATSAPP_PACKAGE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        } catch (t: Throwable) {
            return Result(false, "open", "WhatsApp is not installed.")
        }
        delay(1800)

        // 1b) agar koi chat khula hai to back se main list par aao
        repeat(2) {
            if (service.currentScreenText(20).any { it.contains("Type a message", true) }) {
                service.goBack()
                delay(600)
            }
        }

        // 2) search icon — kai tarah se dhoondho
        val searchOpened = retry(3, 800) {
            service.clickByViewId("menuitem_search") ||
                service.clickByViewId("search") ||
                service.clickByAnyText("Search") ||
                service.clickByAnyText("search")
        }
        if (!searchOpened) return Result(false, "search", "Search button not found in WhatsApp.")
        delay(900)

        // 3) naam type karo
        val typed = retry(3, 500) {
            service.clickAndType(contactName) || service.typeIntoFocusedField(contactName)
        }
        if (!typed) return Result(false, "type search", "Search box did not accept text.")
        delay(1400)

        // 4) result par tap
        val opened = retry(3, 700) {
            service.clickByAnyText(contactName) ||
                service.clickByAnyText(contactName.split(" ").first())
        }
        if (!opened) return Result(false, "contact", "No chat found for '$contactName'.")
        delay(1600)

        // 5) message type karo
        val messageTyped = retry(3, 600) {
            service.clickByViewId("entry") ||
                service.clickByAnyText("Type a message") ||
                service.clickAndType(message)
        } && retry(2, 500) { service.clickAndType(message) || service.typeIntoFocusedField(message) }

        if (!messageTyped) return Result(false, "type message", "Message box did not open.")
        delay(600)

        val visible = service.currentScreenText(30).any {
            it.contains(message.take(12), ignoreCase = true)
        }
        if (!visible) return Result(false, "verify", "Message typed but not visible on screen.")

        if (!autoSend) return Result(true, "ready", "Message typed in $contactName's chat — tap send.")

        val sent = retry(3, 700) {
            service.clickByViewId("send") ||
                service.clickByAnyText("Send") ||
                service.clickByAnyText("\u092d\u0947\u091c\u0947\u0902")
        }
        if (!sent) return Result(false, "send", "Send button not found.")

        delay(900)
        return Result(true, "sent", "Message sent to $contactName.")
    }

    private suspend fun retry(times: Int, waitMs: Long, block: () -> Boolean): Boolean {
        repeat(times) { attempt ->
            if (block()) return true
            if (attempt < times - 1) delay(waitMs)
        }
        return false
    }

    companion object {
        const val WHATSAPP_PACKAGE = "com.whatsapp"
    }
}
