package com.agle.app.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import com.agle.app.guard.AlertItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class CaseRecord(
    val id: String,
    val time: Long,
    val app: String,
    val sender: String,
    val text: String,
    val severity: String,
    val reason: String,
    val masterId: String?
)

/**
 * Every risky message becomes a case with its own ID (AGL-2026-0001).
 * Cases from the same person on the same app are linked under one Master Case (AGL-M-001).
 * Saving a case is only a local record. Nothing is ever reported automatically.
 */
object CaseStore {
    val cases = mutableStateListOf<CaseRecord>()

    private val data = mutableListOf<CaseRecord>()
    private val lock = Any()
    private var loaded = false
    private val main = Handler(Looper.getMainLooper())

    private fun publish() {
        val copy = synchronized(lock) { data.sortedByDescending { it.time } }
        main.post {
            cases.clear()
            cases.addAll(copy)
        }
    }

    fun load(context: Context) {
        synchronized(lock) {
            if (loaded) return
            loaded = true
            val json = try { CaseVault.read(context.applicationContext) } catch (e: Exception) { null }
            if (json != null) {
                try {
                    val arr = JSONArray(json)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        data.add(
                            CaseRecord(
                                id = o.getString("id"),
                                time = o.getLong("time"),
                                app = o.getString("app"),
                                sender = o.getString("sender"),
                                text = o.getString("text"),
                                severity = o.getString("severity"),
                                reason = o.getString("reason"),
                                masterId = o.optString("masterId", "").takeIf { it.isNotEmpty() }
                            )
                        )
                    }
                } catch (e: Exception) {
                    // Unreadable file: start empty rather than crash.
                }
            }
        }
        publish()
    }

    /** Saves one alert as an encrypted case and returns its case ID. */
    fun record(context: Context, item: AlertItem): String {
        load(context)
        var newId = ""
        synchronized(lock) {
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val next = (data.mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 0) + 1
            newId = String.format(Locale.ENGLISH, "AGL-%d-%04d", year, next)

            val key = item.sender.trim().lowercase()
            val related = if (key.isEmpty()) emptyList()
            else data.filter { it.app == item.app && it.sender.trim().lowercase() == key }

            var master: String? = null
            if (related.isNotEmpty()) {
                master = related.firstNotNullOfOrNull { it.masterId } ?: nextMasterId()
                for (i in data.indices) {
                    if (data[i].masterId == null && related.any { it.id == data[i].id }) {
                        data[i] = data[i].copy(masterId = master)
                    }
                }
            }
            data.add(
                CaseRecord(newId, item.time, item.app, item.sender, item.text, item.severity.name, item.reason, master)
            )
            saveLocked(context.applicationContext)
        }
        publish()
        return newId
    }

    fun wipe(context: Context) {
        synchronized(lock) {
            data.clear()
            CaseVault.delete(context.applicationContext)
        }
        publish()
    }

    private fun nextMasterId(): String {
        val n = (data.mapNotNull { it.masterId?.substringAfterLast('-')?.toIntOrNull() }.maxOrNull() ?: 0) + 1
        return String.format(Locale.ENGLISH, "AGL-M-%03d", n)
    }

    private fun saveLocked(context: Context) {
        try {
            val arr = JSONArray()
            data.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("time", c.time)
                        .put("app", c.app)
                        .put("sender", c.sender)
                        .put("text", c.text)
                        .put("severity", c.severity)
                        .put("reason", c.reason)
                        .put("masterId", c.masterId ?: "")
                )
            }
            CaseVault.write(context, arr.toString())
        } catch (e: Exception) {
            // If encryption fails the case stays in memory for this session.
        }
    }
}
