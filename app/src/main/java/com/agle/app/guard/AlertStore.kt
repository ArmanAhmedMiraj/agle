package com.agle.app.guard

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import com.agle.app.ai.Severity

data class AlertItem(
    val time: Long,
    val app: String,
    val sender: String,
    val text: String,
    val severity: Severity,
    val reason: String
)

/** Alerts kept in memory for now. Commit 5 moves them into encrypted storage. */
object AlertStore {
    val alerts = mutableStateListOf<AlertItem>()
    private val main = Handler(Looper.getMainLooper())

    fun add(item: AlertItem) {
        main.post {
            alerts.add(0, item)
            if (alerts.size > 50) alerts.removeAt(alerts.size - 1)
        }
    }
}