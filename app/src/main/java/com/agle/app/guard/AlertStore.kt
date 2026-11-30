package com.agle.app.guard

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import com.agle.app.ai.Severity
import com.agle.app.data.CaseStore

data class AlertItem(
    val time: Long,
    val app: String,
    val sender: String,
    val text: String,
    val severity: Severity,
    val reason: String,
    val caseId: String = ""
)

/** Recent alerts for this session. Each one is also saved as an encrypted case. */
object AlertStore {
    val alerts = mutableStateListOf<AlertItem>()
    private val main = Handler(Looper.getMainLooper())

    /** Saves the alert as an encrypted case and returns the case ID (empty if saving failed). */
    fun add(context: Context, item: AlertItem): String {
        val id = try { CaseStore.record(context.applicationContext, item) } catch (e: Exception) { "" }
        main.post {
            alerts.add(0, item.copy(caseId = id))
            if (alerts.size > 50) alerts.removeAt(alerts.size - 1)
        }
        return id
    }
}
