package com.krishna.assistant.actions

import android.content.Context
import android.content.Intent
import com.krishna.assistant.service.KrishnaAccessibilityService
import kotlinx.coroutines.delay

/**
 * WhatsApp automation — step by step, har step verify hota hai.
 * Direct API nahi, UI hi chalate hain (jaise user karta hai).
 *
 * Steps: open → search → contact → chat → type → verify → send
 */
class WhatsAppFlow(private val context: Context) {

    data class Result(
        val ok: Boolean,
        val step: String,
        val message: String
    )

    suspend fun send(contactName: String, message: String, autoSend: Boolean): Result {
        val service = KrishnaAccessibilityService.instance
            ?: return Result(false, "start", "Accessibility is OFF — enable it in Setup to automate WhatsApp.")

        // 1) WhatsApp kholo (main screen)
        val opened = try {
            context.startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setPackage(WHATSAPP_PACKAGE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
            true
        } catch (t: Throwable) {
            false
        }
        if (!opened) return Result(false, "open", "WhatsApp is not installed.")
        delay(1600)

        // 2) Search icon
        val searchClicked = service.clickByViewId("search") ||
            service.clickByAnyText("Search") ||
            service.clickByAnyText("search")
        if (!searchClicked) return Result(false, "search", "Could not find the search button in WhatsApp.")
        delay(700)

        // 3) Contact name type
        val typedSearch = service.clickAndType(contactName) || service.typeIntoFocusedField(contactName)
        if (!typedSearch) return Result(false, "type search", "Search box did not accept text.")
        delay(1100)

        // 4) Contact par tap
        val chatOpened = service.clickByAnyText(contactName)
        if (!chatOpened) return Result(false, "contact", "No chat found for '$contactName'.")
        delay(1400)

        // 5) Message type
        val typedMessage = service.clickByViewId("entry") ||
            service.clickByAnyText("Type a message") ||
            service.clickAndType(message)

        if (!typedMessage) {
            // entry click ke baad dobara try
            delay(500)
        }
        val finalType = service.clickAndType(message) || service.typeIntoFocusedField(message)
        if (!finalType) return Result(false, "type message", "Message box did not open.")

        delay(500)

        // 6) Verify — message screen par dikh raha hai?
        val screenHasMessage = service.currentScreenText(30).any {
            it.contains(message.take(18), ignoreCase = true)
        }
        if (!screenHasMessage) {
            return Result(false, "verify", "Message was typed but not visible on screen.")
        }

        if (!autoSend) {
            return Result(true, "ready", "Message typed in $contactName's chat — tap send.")
        }

        // 7) Send + verify
        val sent = service.clickByViewId("send") ||
            service.clickByAnyText("Send") ||
            service.clickByAnyText("\u092d\u0947\u091c\u0947\u0902")
        if (!sent) return Result(false, "send", "Send button not found.")
        delay(900)

        val cleared = service.currentScreenText(30).none {
            it.contains("Type a message", ignoreCase = true) && it.contains(message.take(18), ignoreCase = true)
        }

        return Result(
            ok = true,
            step = "sent",
            message = if (cleared) "Message sent to $contactName."
            else "Send tapped — check the chat to confirm."
        )
    }

    companion object {
        const val WHATSAPP_PACKAGE = "com.whatsapp"
    }
}
