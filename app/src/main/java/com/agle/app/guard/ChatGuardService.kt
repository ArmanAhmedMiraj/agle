package com.agle.app.guard

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.agle.app.ai.AgleTextModel
import com.agle.app.ai.ContextEngine
import com.agle.app.ai.Severity

/**
 * Chat Guard reads the chat that is open on screen, only in the messaging apps she has switched on.
 * Unlike notifications, it can see HER earlier messages, so the context engine can tell
 * a message she asked for from one she refused. It works only while she has turned the service on in Settings.
 * Message sides are guessed from where the bubble sits on the screen, so this is a best-effort reading.
 */
class ChatGuardService : AccessibilityService() {

    private data class Line(val text: String, val left: Int, val right: Int, val top: Int)

    private val handler = Handler(Looper.getMainLooper())
    private val model by lazy { AgleTextModel.load(applicationContext) }
    private val seen = LinkedHashSet<String>()
    private val scan = Runnable { scanNow() }
    private val timeOnly = Regex("^\\d{1,2}[:.]\\d{2}(\\s?[AaPp][Mm])?$")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (Platforms.watchedName(applicationContext, pkg) == null) return
        // Wait a moment so one scroll or one new message is read only once.
        handler.removeCallbacks(scan)
        handler.postDelayed(scan, 700)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(scan)
        super.onDestroy()
    }

    private fun scanNow() {
        try {
            val root = rootInActiveWindow ?: return
            val pkg = root.packageName?.toString() ?: return
            val app = Platforms.watchedName(applicationContext, pkg) ?: return
            val width = resources.displayMetrics.widthPixels
            val height = resources.displayMetrics.heightPixels

            val lines = ArrayList<Line>()
            collect(root, lines, 0)
            lines.sortBy { it.top }

            // Bubbles that sit far to the right are hers. Everything else is treated as theirs.
            val hers = lines.filter { it.right > width * 0.88 && it.left > width * 0.2 }
            val theirs = lines.filter { it !in hers }

            // The name at the top of the chat tells who is writing. If it is not found, cases are not linked.
            val title = lines.filter { it.top < height * 0.15 }.minByOrNull { it.top }?.text ?: ""

            for (line in theirs) {
                val key = "$pkg|${line.text}"
                if (!seen.add(key)) continue
                if (seen.size > 600) seen.remove(seen.first())

                val earlier = hers.filter { it.top < line.top }.takeLast(3).joinToString(" . ") { it.text }
                val result = ContextEngine.assess(model, line.text, earlier)
                if (result.severity == Severity.NONE) continue

                val caseId = AlertStore.add(
                    applicationContext,
                    AlertItem(System.currentTimeMillis(), app, title, line.text, result.severity, result.reason)
                )
                // A card slides in over the chat right away. If Android refuses it, the top notification is used.
                val shown = AlertPopup.show(this, result.severity, app, caseId, result.reason)
                if (!shown) showAlertNotification(applicationContext, result.severity, app, caseId, result.reason)
            }
        } catch (e: Exception) {
            // Never crash because of one odd screen.
        }
    }

    private fun collect(node: AccessibilityNodeInfo, out: MutableList<Line>, depth: Int) {
        if (depth > 40) return
        val text = node.text?.toString()?.trim().orEmpty()
        val cls = node.className?.toString().orEmpty()
        if (text.length >= 2 && cls.contains("TextView") && !node.isEditable && !timeOnly.matches(text)) {
            val r = Rect()
            node.getBoundsInScreen(r)
            if (r.width() > 0 && r.height() > 0) out.add(Line(text, r.left, r.right, r.top))
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collect(child, out, depth + 1)
        }
    }
}
