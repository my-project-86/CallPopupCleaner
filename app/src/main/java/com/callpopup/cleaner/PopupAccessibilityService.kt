package com.callpopup.cleaner

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager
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

    private var lastAfterCallClick = 0L
    private var rapidoVolumeBeforeMute: Int? = null
    private val rapidoRestoreRunnable = Runnable { restoreRapidoVolume() }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventPackage = event.packageName?.toString().orEmpty()
        if (eventPackage.contains("rapido", ignoreCase = true)) {
            handleRapidoEvent(event)
            return
        }
        if (eventPackage != TARGET_PACKAGE && event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return

        val root = windows.firstOrNull { it.root?.packageName?.toString() == TARGET_PACKAGE }?.root ?: return
        // Check the post-block sheet first. Avoid a full-tree text concatenation before
        // acting; scan nodes once and stop as soon as a distinctive marker and close target exist.
        if (FeaturePreferences.isEnabled(this, FeaturePreferences.BLOCK_POPUP_KEY, true)) {
            val scan = scanBlockPopup(root)
            if (scan.first && !blockPopupWasVisible) {
                blockPopupWasVisible = true
                val closed = scan.second?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
                if (!closed) performGlobalAction(GLOBAL_ACTION_BACK)
                Log.d(TAG, "Post-block popup dismissed on first matching accessibility event")
                return
            }
            if (!scan.first) blockPopupWasVisible = false
        }

        val screenText = collectText(root).lowercase()
        // Preserve only a clearly identified incoming-call screen. Generic labels such as
        // "answer", "ringing" or "call in progress" can also appear during outgoing calls.
        val hasIncomingLabel = listOf(
            "incoming call", "incoming voice call", "incoming video call",
            "incoming audio call", "reject call"
        ).any { screenText.contains(it) }
        val hasAnswerAndDecline = screenText.contains("answer") &&
            (screenText.contains("decline") || screenText.contains("reject"))
        val incomingCallVisible = hasIncomingLabel || hasAnswerAndDecline

        if (FeaturePreferences.isEnabled(this, FeaturePreferences.TRUECALLER_KEY, true) && !incomingCallVisible) {
            val now = System.currentTimeMillis()
            if (now - lastAfterCallClick >= 800) {
                val close = findCloseButton(root)
                if (close != null && close.isEnabled && close.isClickable &&
                    close.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    lastAfterCallClick = now
                    Log.d(TAG, "Truecaller non-incoming popup close button clicked")
                }
            }
        }

        if (FeaturePreferences.isEnabled(this, FeaturePreferences.SPAM_AGENT_KEY, false) &&
            agentStillActive()) {
            runSpamAgentStep(root)
        }
    }


    private fun handleRapidoEvent(event: AccessibilityEvent) {
        if (!FeaturePreferences.isEnabled(this, FeaturePreferences.RAPIDO_MUTE_KEY, false)) {
            restoreRapidoVolume()
            return
        }

        val eventText = event.text.joinToString(" ") { it.toString() }.lowercase()
        val source = event.source
        val sourceText = listOfNotNull(source?.text?.toString(), source?.contentDescription?.toString())
            .joinToString(" ").lowercase()
        val rootText = rootInActiveWindow?.let { collectText(it) }?.lowercase().orEmpty()

        val reachedControlClicked = event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED &&
            (eventText.contains("reached") || sourceText.contains("reached") || rootText.contains("reached"))
        val arrivalAnnouncementChanged = event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            listOf(
                "you have reached", "reached the pickup", "reached the drop",
                "reached your pickup", "reached your drop", "arrived at pickup",
                "arrived at drop", "arrived at the location"
            ).any { phrase -> eventText.contains(phrase) || rootText.contains(phrase) }

        if (reachedControlClicked || arrivalAnnouncementChanged) {
            muteRapidoAnnouncementTemporarily()
        }
    }

    private fun muteRapidoAnnouncementTemporarily() {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        if (rapidoVolumeBeforeMute == null) {
            rapidoVolumeBeforeMute = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        }
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        handler.removeCallbacks(rapidoRestoreRunnable)
        handler.postDelayed(rapidoRestoreRunnable, 5_000L)
        Log.d(TAG, "Rapido arrival announcement: temporary media mute")
    }

    private fun restoreRapidoVolume() {
        handler.removeCallbacks(rapidoRestoreRunnable)
        val previous = rapidoVolumeBeforeMute ?: return
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager
        if (audio != null && audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, previous, 0)
        }
        rapidoVolumeBeforeMute = null
        Log.d(TAG, "Rapido temporary mute ended; previous media volume restored when unchanged")
    }

    private fun scanBlockPopup(root: AccessibilityNodeInfo): Pair<Boolean, AccessibilityNodeInfo?> {
        var markerFound = false
        var closeNode: AccessibilityNodeInfo? = null
        fun visit(node: AccessibilityNodeInfo) {
            if (markerFound && closeNode != null) return
            val label = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                .joinToString(" ").lowercase()
            if (label.contains("you blocked") ||
                (label.contains("help the community") &&
                 (label.contains("suggest a name") || label.contains("is the name correct")))) {
                markerFound = true
            }
            val closeLabel = listOfNotNull(node.text?.toString(), node.contentDescription?.toString(),
                node.viewIdResourceName).joinToString(" ").lowercase()
            if (closeNode == null && (closeLabel.contains("close") || closeLabel.contains("dismiss")) &&
                node.isClickable && node.isEnabled) closeNode = node
            if (markerFound && closeNode != null) return
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                visit(child)
                if (markerFound && closeNode != null) return
            }
        }
        visit(root)
        return Pair(markerFound, closeNode)
    }

    private fun findCloseButton(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val description = node.contentDescription?.toString()?.lowercase().orEmpty()
        val text = node.text?.toString()?.lowercase().orEmpty()
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        val matches = listOf("close", "dismiss").any { key ->
            description.contains(key) || text == key || viewId.contains(key)
        }
        if (matches) {
            if (node.isClickable && node.isEnabled) return node
            val parent = node.parent
            if (parent != null && parent.isClickable && parent.isEnabled) return parent
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findCloseButton(child)
            if (found != null) return found
        }
        return null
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
        restoreRapidoVolume()
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        restoreRapidoVolume()
        super.onDestroy()
    }
}
