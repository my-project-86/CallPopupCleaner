package com.callpopup.cleaner

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log

class PopupAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "CallPopupCleaner"
        private const val TARGET_PACKAGE = "com.truecaller"
    }

    private var lastClick = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!com.callpopup.cleaner.core.FeaturePreferences.isEnabled(this, com.callpopup.cleaner.core.FeaturePreferences.TRUECALLER_KEY, true)) return
        if (event == null) return

        // React immediately. No Handler, no postDelayed.
        val pkg = event.packageName?.toString()

        if (pkg != TARGET_PACKAGE &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        findAndCloseTruecallerPopup()
    }

    private fun findAndCloseTruecallerPopup() {
        val now = System.currentTimeMillis()
        if (now - lastClick < 800) return

        val targetWindow = windows.firstOrNull {
            it.root?.packageName?.toString() == TARGET_PACKAGE
        } ?: return

        val root = targetWindow.root ?: return
        val closeNode = findCloseButton(root) ?: return

        if (closeNode.isEnabled && closeNode.isClickable) {
            if (closeNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                lastClick = now
                Log.d(TAG, "Truecaller popup closed immediately")
            }
        }
    }

    private fun findCloseButton(
        node: AccessibilityNodeInfo
    ): AccessibilityNodeInfo? {

        val description = node.contentDescription
            ?.toString()?.lowercase() ?: ""

        val text = node.text?.toString()
            ?.lowercase() ?: ""

        val viewId = node.viewIdResourceName
            ?.lowercase() ?: ""

        val keywords = listOf("close", "dismiss")

        val matches = keywords.any {
            description.contains(it) ||
            text == it ||
            viewId.contains(it)
        }

        if (matches) {
            if (node.isClickable && node.isEnabled) return node

            val parent = node.parent
            if (parent != null && parent.isClickable && parent.isEnabled) {
                return parent
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = findCloseButton(child)
            if (result != null) return result
        }

        return null
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }
}
