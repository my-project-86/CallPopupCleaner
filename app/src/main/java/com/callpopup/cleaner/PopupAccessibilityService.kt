package com.callpopup.cleaner

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.callpopup.cleaner.core.FeaturePreferences

class PopupAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "PocketPilot"
        private const val TARGET_PACKAGE = "com.truecaller"
        private const val GESTURE_HOLD_MS = 650L
        private const val STEP_DELAY_MS = 500L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var blockPopupWasVisible = false
    private var spamActionPending = false
    private var lastSpamAction = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val root = windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root
            ?: return
        val text = collectText(root).lowercase()

        val isPostBlockPopup = text.contains("you blocked") ||
            (text.contains("help the community") &&
             (text.contains("suggest a name") || text.contains("is the name correct")))

        if (FeaturePreferences.isEnabled(this, FeaturePreferences.BLOCK_POPUP_KEY, true)) {
            if (isPostBlockPopup && !blockPopupWasVisible) {
                blockPopupWasVisible = true
                // Act on the first accessibility event that exposes the sheet. No timer/debounce.
                val close = findCloseControl(root)
                val closed = close?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
                if (!closed) performGlobalAction(GLOBAL_ACTION_BACK)
                Log.d(TAG, "Post-block popup close requested immediately")
                return
            }
            if (!isPostBlockPopup) blockPopupWasVisible = false
        }

        if (FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_AGENT_KEY, false) &&
            agentStillActive()) {
            runSpamAgentStep(root)
        }

        // Do not dismiss incoming-call UI. Keep the existing after-call detector.
        val incoming = listOf("incoming call", "calling...", "answer call", "decline call")
            .any { text.contains(it) }
        val afterCall = listOf("call ended", "call duration", "call summary", "after call", "call details")
            .any { text.contains(it) }
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.TRUECALLER_KEY, true) &&
            !incoming && afterCall) {
            findCloseControl(root)?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }
    }

    private fun findCloseControl(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root) { node ->
            val label = listOfNotNull(node.text?.toString(), node.contentDescription?.toString(),
                node.viewIdResourceName).joinToString(" ").lowercase()
            if (node.isClickable && (label.contains("close") || label.contains("dismiss") ||
                    label.endsWith(":id/close") || label.endsWith(":id/iv_close"))) nodes.add(node)
        }
        if (nodes.isNotEmpty()) return nodes.first()

        // The Truecaller post-block sheet has an X at the top-right. Only use the
        // top-right clickable control while the distinctive post-block text is present.
        val screen = Rect()
        root.getBoundsInScreen(screen)
        var candidate: AccessibilityNodeInfo? = null
        var best = Int.MAX_VALUE
        collectNodes(root) { node ->
            if (!node.isClickable || !node.isEnabled) return@collectNodes
            val b = Rect().also(node::getBoundsInScreen)
            val nearTopRight = b.centerX() > screen.width() * 0.78 &&
                b.top < screen.height() * 0.30 && b.width() < screen.width() * 0.22 &&
                b.height() < screen.height() * 0.16
            if (nearTopRight) {
                val score = b.top + (screen.width() - b.right)
                if (score < best) { best = score; candidate = node }
            }
        }
        return candidate
    }

    private fun runSpamAgentStep(root: AccessibilityNodeInfo) {
        if (spamActionPending || System.currentTimeMillis() - lastSpamAction < STEP_DELAY_MS) return
        if (!isSpamFilterSelected(root)) return

        val rows = findVisibleRows(root)
        if (rows.isEmpty()) return
        spamActionPending = true
        lastSpamAction = System.currentTimeMillis()

        val trash = findActionNode(root, listOf("delete", "trash", "remove"))
        if (trash != null) {
            rows.filter { !it.isSelected && !it.isChecked && it.isEnabled }
                .forEach { it.performAction(AccessibilityNodeInfo.ACTION_CLICK) }
            handler.postDelayed({
                if (agentStillActive()) {
                    val fresh = currentTruecallerRoot()
                    if (fresh != null && isSpamFilterSelected(fresh)) {
                        findActionNode(fresh, listOf("delete", "trash", "remove"))
                            ?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    }
                }
                spamActionPending = false
            }, STEP_DELAY_MS)
            return
        }

        val first = rows.first()
        val bounds = Rect().also(first::getBoundsInScreen)
        val path = Path().apply { moveTo(bounds.exactCenterX(), bounds.exactCenterY()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, GESTURE_HOLD_MS))
            .build()
        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                Log.d(TAG, "Long-press sent to first visible Spam row")
                spamActionPending = false
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.w(TAG, "Spam row long-press was cancelled")
                spamActionPending = false
            }
        }, null)
        if (!dispatched) spamActionPending = false
    }

    private fun agentStillActive(): Boolean =
        FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_AGENT_KEY, false) &&
        FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_RUNNING_KEY, false) &&
        !FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_PAUSED_KEY, false)

    private fun currentTruecallerRoot(): AccessibilityNodeInfo? =
        windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root

    private fun isSpamFilterSelected(root: AccessibilityNodeInfo): Boolean {
        var selected = false
        collectNodes(root) { node ->
            val label = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                .joinToString(" ").trim().equals("spam", true)
            if (label && (node.isSelected || node.isChecked ||
                    node.contentDescription?.contains("selected", true) == true)) selected = true
        }
        return selected
    }

    private fun findVisibleRows(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val screen = Rect()
        root.getBoundsInScreen(screen)
        val minHeight = (resources.displayMetrics.density * 42).toInt()
        val maxHeight = (resources.displayMetrics.density * 170).toInt()
        val rows = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root) { node ->
            val b = Rect().also(node::getBoundsInScreen)
            val h = b.height()
            val hasText = !node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()
            if (node.isClickable && hasText && b.top > screen.height() * 0.20 &&
                b.width() > screen.width() * 0.55 && h in minHeight..maxHeight) rows.add(node)
        }
        return rows.distinctBy { node ->
            val b = Rect().also(node::getBoundsInScreen)
            "${b.left}:${b.top}:${b.right}:${b.bottom}"
        }.sortedBy { Rect().also(it::getBoundsInScreen).top }
    }

    private fun findActionNode(root: AccessibilityNodeInfo, terms: List<String>): AccessibilityNodeInfo? {
        var found: AccessibilityNodeInfo? = null
        collectNodes(root) { node ->
            if (found != null) return@collectNodes
            val values = listOfNotNull(node.text?.toString(), node.contentDescription?.toString(), node.viewIdResourceName)
            if (values.any { value -> terms.any { value.contains(it, true) } } && node.isClickable) found = node
        }
        return found
    }

    private fun collectText(node: AccessibilityNodeInfo): String {
        val parts = mutableListOf<String>()
        node.text?.toString()?.let(parts::add)
        node.contentDescription?.toString()?.let(parts::add)
        for (i in 0 until node.childCount) node.getChild(i)?.let { parts.add(collectText(it)) }
        return parts.joinToString(" ")
    }

    private fun collectNodes(root: AccessibilityNodeInfo, visit: (AccessibilityNodeInfo) -> Unit) {
        visit(root)
        for (i in 0 until root.childCount) root.getChild(i)?.let { collectNodes(it, visit) }
    }

    override fun onInterrupt() {
        spamActionPending = false
        blockPopupWasVisible = false
        Log.d(TAG, "Accessibility service interrupted")
    }
}
