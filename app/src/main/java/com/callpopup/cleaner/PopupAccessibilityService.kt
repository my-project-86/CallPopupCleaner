package com.callpopup.cleaner

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log
import com.callpopup.cleaner.core.FeaturePreferences

class PopupAccessibilityService : AccessibilityService() {
    companion object { private const val TAG = "PocketPilot"; private const val TARGET_PACKAGE = "com.truecaller" }
    private var lastClick = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()
        if (pkg != TARGET_PACKAGE && event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return
        val root = windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root ?: return
        val text = collectText(root).lowercase()

        // Block-confirmation sheets have a clear "You blocked" marker and a close control.
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.BLOCK_POPUP_KEY, true) &&
            (text.contains("you blocked") || text.contains("help the community") && text.contains("suggest a name"))) {
            clickClose(root, "block confirmation")
            return
        }

        // Keep the original after-call cleaner behind its own toggle. Ignore obvious incoming-call UI.
        val incoming = listOf("incoming call", "calling...", "answer", "decline").any { text.contains(it) }
        val afterCallMarker = listOf("call ended", "call duration", "call summary", "after call").any { text.contains(it) }
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.TRUECALLER_KEY, true) &&
            !incoming && (afterCallMarker || text.contains("call details"))) {
            clickClose(root, "after-call")
        }
    }

    private fun clickClose(root: AccessibilityNodeInfo, reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastClick < 700) return
        val close = findCloseButton(root) ?: return
        if (close.isEnabled && close.isClickable && close.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            lastClick = now
            Log.d(TAG, "Closed Truecaller $reason popup")
        }
    }

    private fun collectText(node: AccessibilityNodeInfo): String {
        val parts = mutableListOf<String>()
        node.text?.toString()?.let(parts::add)
        node.contentDescription?.toString()?.let(parts::add)
        for (i in 0 until node.childCount) node.getChild(i)?.let { parts.add(collectText(it)) }
        return parts.joinToString(" ")
    }

    private fun findCloseButton(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        val text = node.text?.toString()?.lowercase().orEmpty()
        val id = node.viewIdResourceName?.lowercase().orEmpty()
        if (listOf("close", "dismiss").any { desc.contains(it) || text == it || id.contains(it) }) {
            if (node.isClickable && node.isEnabled) return node
            node.parent?.let { if (it.isClickable && it.isEnabled) return it }
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { findCloseButton(it)?.let { found -> return found } }
        return null
    }

    override fun onInterrupt() { Log.d(TAG, "Accessibility service interrupted") }
}
