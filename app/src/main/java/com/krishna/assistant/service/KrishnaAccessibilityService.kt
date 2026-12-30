package com.krishna.assistant.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Krishna ke HAATH — accessibility se phone control.
 *
 * Ye service user khud ON karta hai (Settings → Accessibility).
 * Iske bina bhi app chalta hai, bas phone-control wale kaam nahi honge.
 */
class KrishnaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Abhi koi event processing nahi — actions maang par chalte hain.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    // ---------- Global actions ----------

    fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun openRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun openNotificationShade(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        } else {
            false
        }

    fun lockScreen(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }

    fun takeScreenshot(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }

    // ---------- Node actions ----------

    fun clickByText(text: String): Boolean {
        val root = rootOrNull() ?: return false
        val matches = root.findAccessibilityNodeInfosByText(text).orEmpty()
        for (node in matches) {
            val target = clickableTarget(node) ?: continue
            if (target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        }
        return false
    }

    /** WhatsApp ke send button jaisa element resource-id se dhoondhna. */
    fun clickByViewId(viewIdPart: String): Boolean {
        val root = rootOrNull() ?: return false
        val node = findByIdPart(root, viewIdPart.lowercase()) ?: return false
        if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        return clickableTarget(node)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }

    /** text YA contentDescription me kahin bhi match ho to click (search icons ke liye). */
    fun clickByAnyText(part: String): Boolean {
        val root = rootOrNull() ?: return false
        val needle = part.lowercase()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var scanned = 0

        while (queue.isNotEmpty() && scanned < 400) {
            val node = queue.removeFirst()
            scanned++

            val label = (node.text?.toString().orEmpty() + " " +
                node.contentDescription?.toString().orEmpty()).lowercase()

            if (label.contains(needle)) {
                if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                clickableTarget(node)?.let { if (it.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true }
            }

            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return false
    }

    /** EditText dhoondh ke click karo, phir text set karo (search boxes ke liye). */
    fun clickAndType(text: String): Boolean {
        val root = rootOrNull() ?: return false
        val editable = findEditable(root) ?: return false
        editable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        editable.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return editable.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findEditable(child)?.let { return it }
        }
        return null
    }

    fun typeIntoFocusedField(text: String): Boolean {
        val root = rootOrNull() ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        val args = Bundle().apply {
            putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text
            )
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun scrollForward(): Boolean {
        val root = rootOrNull() ?: return false
        val scrollable = findScrollable(root) ?: return false
        return scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    }

    /** Kis app me hain abhi — verification ke liye. */
    fun currentPackage(): String? = try {
        rootInActiveWindow?.packageName?.toString()
    } catch (t: Throwable) {
        null
    }

    fun currentScreenText(limit: Int = 12): List<String> {
        val root = rootOrNull() ?: return emptyList()
        val out = ArrayList<String>()
        collectTexts(root, out, limit)
        return out
    }

    private fun rootOrNull(): AccessibilityNodeInfo? = try {
        rootInActiveWindow
    } catch (t: Throwable) {
        null
    }

    private fun clickableTarget(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var hops = 0
        while (current != null && hops < 6) {
            if (current.isClickable && current.isEnabled) return current
            current = current.parent
            hops++
        }
        return null
    }

    private fun findByIdPart(node: AccessibilityNodeInfo, part: String): AccessibilityNodeInfo? {
        val id = node.viewIdResourceName?.lowercase().orEmpty()
        if (id.contains(part) && node.isEnabled) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findByIdPart(child, part)
            if (found != null) return found
        }
        return null
    }

    private fun findScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findScrollable(child)
            if (found != null) return found
        }
        return null
    }

    private fun collectTexts(
        node: AccessibilityNodeInfo,
        out: MutableList<String>,
        limit: Int
    ) {
        if (out.size >= limit) return
        val text = node.text?.toString()?.trim().orEmpty()
        if (text.length > 1 && text !in out) out.add(text)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectTexts(child, out, limit)
            if (out.size >= limit) return
        }
    }

    companion object {
        @Volatile
        var instance: KrishnaAccessibilityService? = null
            private set

        val isRunning: Boolean get() = instance != null
    }
}
