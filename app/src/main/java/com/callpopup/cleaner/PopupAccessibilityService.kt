package com.callpopup.cleaner

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.os.Handler
import android.os.Looper
import android.util.Log

class PopupAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastClick = 0L

    companion object {
        private const val TAG = "CallPopupCleaner"
        private const val TARGET_PACKAGE = "com.truecaller"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val eventPackage = event.packageName?.toString()

        // Ignore events from every other app.
        if (eventPackage != TARGET_PACKAGE) return

        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            findAndCloseTruecallerPopup()
        }, 1200)
    }

    private fun findAndCloseTruecallerPopup() {
        val now = System.currentTimeMillis()
        if (now - lastClick < 3000) return

        // Search only windows belonging to Truecaller.
        val targetWindow = windows.firstOrNull {
            it.root?.packageName?.toString() == TARGET_PACKAGE
        } ?: return

        val root = targetWindow.root ?: return

        val closeNode = findCloseButton(root) ?: return

        if (closeNode.isEnabled && closeNode.isClickable) {
            val clicked = closeNode.performAction(
                AccessibilityNodeInfo.ACTION_CLICK
            )

            if (clicked) {
                lastClick = now
                Log.d(TAG, "Truecaller close button clicked")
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

        val keywords = listOf(
            "close", "dismiss", "close button",
            "dismiss popup"
        )

        val matches = keywords.any {
            description.contains(it) ||
            text == it ||
            viewId.contains(it)
        }

        val isButton = node.className?.toString()
            ?.contains("Button", ignoreCase = true) == true

        if (matches && node.isClickable && node.isEnabled) {
            return node
        }

        // Search child elements recursively.
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = findCloseButton(child)
            if (result != null) return result
        }

        return null
    }

    override fun onInterrupt() {
        handler.removeCallbacksAndMessages(null)
    }
}
