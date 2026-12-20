package com.callpopup.cleaner

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Rect
import com.callpopup.cleaner.core.FeaturePreferences

class PopupAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "PocketPilot"
        private const val TARGET_PACKAGE = "com.truecaller"
        private const val STEP_DELAY_MS = 650L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastPopupDismiss = 0L
    private var spamActionPending = false
    private var lastSpamAction = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()
        if (pkg != TARGET_PACKAGE && event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return
        val root = windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root ?: return
        val text = collectText(root).lowercase()

        // These exact confirmation markers only appear after the user blocks a number.
        // BACK dismisses the modal sheet even when its X icon has no accessibility label.
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.BLOCK_POPUP_KEY, true) &&
            (text.contains("you blocked") ||
             (text.contains("help the community") && (text.contains("suggest a name") || text.contains("is the name correct"))))) {
            val now = System.currentTimeMillis()
            if (now - lastPopupDismiss > 900) {
                lastPopupDismiss = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                Log.d(TAG, "Dismissed Truecaller post-block confirmation")
            }
            return
        }

        // Spam cleanup is restricted to an explicitly selected Spam filter.
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_AGENT_KEY, false) &&
            FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_RUNNING_KEY, false) &&
            !FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_PAUSED_KEY, false)) {
            runSpamAgentStep()
        }

        // Preserve the incoming-call popup: only close known after-call screens.
        val incoming = listOf("incoming call", "calling...", "answer call", "decline call").any { text.contains(it) }
        val afterCallMarker = listOf("call ended", "call duration", "call summary", "after call").any { text.contains(it) }
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.TRUECALLER_KEY, true) &&
            !incoming && (afterCallMarker || text.contains("call details"))) {
            findCloseButton(root)?.let { close ->
                if (close.isEnabled && close.isClickable) close.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
        }
    }

    private fun runSpamAgentStep() {
        if (spamActionPending) return
        val now = System.currentTimeMillis()
        if (now - lastSpamAction < 900) return
        val root = windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root ?: return
        if (!isSpamFilterSelected(root)) return

        spamActionPending = true
        lastSpamAction = now
        val delete = findActionNode(root, listOf("delete", "trash", "remove"))
        if (delete != null && delete.isEnabled && delete.isClickable) {
            // Selection mode is already open. Select every visible, unselected spam row,
            // then invoke the explicit trash action.
            val rows = findVisibleRows(root)
            rows.forEach { row ->
                if (!row.isSelected && row.isEnabled && row.isClickable) {
                    row.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }
            handler.postDelayed({
                if (agentStillActive()) {
                    val fresh = currentTruecallerRoot()
                    if (fresh != null && isSpamFilterSelected(fresh)) {
                        val trash = findActionNode(fresh, listOf("delete", "trash", "remove"))
                        if (trash != null && trash.isEnabled && trash.isClickable) {
                            trash.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                            handler.postDelayed({ confirmDeleteIfPresent() }, STEP_DELAY_MS)
                        }
                    }
                }
                spamActionPending = false
            }, STEP_DELAY_MS)
            return
        }

        // Enter multi-select using a long-press on the first visible spam-filter row.
        val first = findVisibleRows(root).firstOrNull()
        if (first == null || !first.isEnabled) {
            spamActionPending = false
            return
        }
        val started = first.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK)
        if (!started) {
            Log.w(TAG, "Spam row did not expose long-click; no deletion performed")
        }
        handler.postDelayed({ spamActionPending = false }, STEP_DELAY_MS)
    }

    private fun confirmDeleteIfPresent() {
        if (!agentStillActive()) return
        val root = currentTruecallerRoot() ?: return
        if (!isSpamFilterSelected(root)) return
        val confirmation = findActionNode(root, listOf("delete", "delete calls", "confirm", "ok"))
        if (confirmation != null && confirmation.isEnabled && confirmation.isClickable) {
            confirmation.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            Log.d(TAG, "Confirmed deletion of selected Spam-filter entries")
        }
    }

    private fun agentStillActive(): Boolean =
        FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_AGENT_KEY, false) &&
        FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_RUNNING_KEY, false) &&
        !FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_PAUSED_KEY, false)

    private fun currentTruecallerRoot(): AccessibilityNodeInfo? =
        windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root

    private fun isSpamFilterSelected(root: AccessibilityNodeInfo): Boolean {
        val screen = Rect()
        root.getBoundsInScreen(screen)
        val spamNodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root) { node ->
            val label = (node.text?.toString() ?: node.contentDescription?.toString()).orEmpty().trim().equals("spam", true)
            val bounds = Rect().also(node::getBoundsInScreen)
            if (label && bounds.top < screen.height() * 0.32) spamNodes.add(node)
        }
        // Never infer selection from the word "Spam" alone. Android must expose selected/checked state.
        return spamNodes.any { it.isSelected || it.isChecked }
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

    private fun findCloseButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? =
        findActionNode(root, listOf("close", "dismiss"))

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
        Log.d(TAG, "Accessibility service interrupted")
    }
}
