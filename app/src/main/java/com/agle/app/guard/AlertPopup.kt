package com.agle.app.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.agle.app.MainActivity
import com.agle.app.ai.Severity

/**
 * The alert card that slides in from the side over the chat she is reading.
 * It is drawn by Chat Guard (an accessibility overlay), so it needs no extra permission.
 * It never shows the message text. Buttons open proof capture, help or her cases.
 */
object AlertPopup {
    private val main = Handler(Looper.getMainLooper())
    private var current: View? = null
    private var manager: WindowManager? = null
    private var hide: Runnable? = null

    /** Returns true if the card was shown. */
    fun show(service: AccessibilityService, severity: Severity, app: String, caseId: String, reason: String): Boolean {
        return try {
            main.post { build(service, severity, app, caseId, reason) }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun dismiss() {
        hide?.let { main.removeCallbacks(it) }
        hide = null
        val v = current ?: return
        current = null
        try { manager?.removeView(v) } catch (e: Exception) { /* already gone */ }
    }

    private fun build(service: AccessibilityService, severity: Severity, app: String, caseId: String, reason: String) {
        try {
            dismiss()
            val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            manager = wm
            val d = service.resources.displayMetrics.density
            fun dp(v: Int) = (v * d).toInt()

            val accent = when (severity) {
                Severity.CRITICAL -> Color.parseColor("#7B1038")
                Severity.HIGH -> Color.parseColor("#C7366F")
                else -> Color.parseColor("#D98A1E")
            }

            val card = LinearLayout(service).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(3), accent)
                }
                elevation = dp(10).toFloat()
            }

            fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(service).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            val where = if (app.isNotBlank()) " · $app" else ""
            card.addView(label("⚠ আগলে সতর্কতা: ${severity.bangla}$where", 16f, accent, true))
            if (reason.isNotBlank()) {
                card.addView(label(reason, 13.5f, Color.parseColor("#5E4A6B")).apply { setPadding(0, dp(4), 0, 0) })
            }
            if (caseId.isNotBlank()) {
                card.addView(label("কেস $caseId সংরক্ষিত হয়েছে", 12.5f, Color.parseColor("#5A2E91"), true).apply { setPadding(0, dp(4), 0, 0) })
            }

            fun open(target: String) {
                dismiss()
                service.startActivity(
                    Intent(service, MainActivity::class.java).apply {
                        putExtra("open", target)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
            }

            fun button(text: String, fill: Int, textColor: Int, onClick: () -> Unit) = TextView(service).apply {
                this.text = text
                textSize = 13.5f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                background = GradientDrawable().apply { setColor(fill); cornerRadius = dp(12).toFloat() }
                setOnClickListener { onClick() }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(3), 0, dp(3), 0) }
            }

            val row = LinearLayout(service).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, 0)
                addView(button("প্রমাণ নিন", accent, Color.WHITE) { open("proof") })
                addView(button("সাহায্য", Color.parseColor("#F1E6F7"), Color.parseColor("#4A2470")) { open("help") })
                addView(button("বন্ধ", Color.parseColor("#F4F0F6"), Color.parseColor("#5E4A6B")) { dismiss() })
            }
            card.addView(row)

            val screenWidth = service.resources.displayMetrics.widthPixels
            val params = WindowManager.LayoutParams(
                minOf(dp(340), (screenWidth * 0.94f).toInt()),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = dp(8)
                y = dp(80)
            }

            wm.addView(card, params)
            current = card

            // Slides in from the right edge.
            card.translationX = screenWidth.toFloat()
            card.animate().translationX(0f).setDuration(280).start()

            val r = Runnable { dismiss() }
            hide = r
            main.postDelayed(r, 15000)
        } catch (e: Exception) {
            // If the overlay cannot be drawn, the top notification is shown by the caller on the next alert.
        }
    }
}
