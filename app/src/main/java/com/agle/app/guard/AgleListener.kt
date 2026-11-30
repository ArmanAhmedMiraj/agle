package com.agle.app.guard

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.agle.app.MainActivity
import com.agle.app.ai.AgleTextModel
import com.agle.app.ai.ContextEngine
import com.agle.app.ai.ImageShield
import com.agle.app.ai.Severity
import java.util.concurrent.Executors

const val ALERT_CHANNEL = "agle_alerts"

private fun openAgle(context: android.content.Context, target: String, code: Int): PendingIntent {
    val i = Intent(context, MainActivity::class.java).apply {
        putExtra("open", target)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return PendingIntent.getActivity(
        context, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

/**
 * Shows Agle's own alert. It slides down from the top of the screen over whatever app she is using,
 * with buttons to collect proof or get help. The message text is never put in the notification.
 */
fun showAlertNotification(
    context: android.content.Context,
    severity: Severity,
    app: String = "",
    caseId: String = "",
    reason: String = ""
) {
    val nm = context.getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= 26) {
        val ch = NotificationChannel(ALERT_CHANNEL, "আগলে সতর্কতা", NotificationManager.IMPORTANCE_HIGH)
        ch.enableVibration(true)
        nm.createNotificationChannel(ch)
    }
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) return

    val where = if (app.isNotBlank()) " · $app" else ""
    val caseLine = if (caseId.isNotBlank()) "কেস $caseId সংরক্ষিত হয়েছে। " else ""
    val detail = if (reason.isNotBlank()) reason else "একটি বার্তায় ঝুঁকি পাওয়া গেছে।"

    val n = NotificationCompat.Builder(context, ALERT_CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_warning)
        .setContentTitle("আগলে: ${severity.bangla}$where")
        .setContentText(caseLine + detail)
        .setStyle(NotificationCompat.BigTextStyle().bigText(caseLine + detail))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setAutoCancel(true)
        .setContentIntent(openAgle(context, "alerts", 1))
        .addAction(0, "প্রমাণ নিন", openAgle(context, "proof", 2))
        .addAction(0, "সাহায্য", openAgle(context, "help", 3))
        .addAction(0, "কেস দেখুন", openAgle(context, "cases", 4))
        .build()
    NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), n)
}

class AgleListener : NotificationListenerService() {

    private val model by lazy { AgleTextModel.load(applicationContext) }

    // Remembers recent messages so the same notification is not analysed twice.
    private val seen = LinkedHashSet<String>()

    // Pictures are checked on a separate thread so notifications are never slowed down.
    private val worker = Executors.newSingleThreadExecutor()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            // Only platforms the user has switched on in Agle are checked.
            val app = Platforms.watchedName(applicationContext, sbn.packageName) ?: return
            val n = sbn.notification
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

            val extras = n.extras
            val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()

            checkPicture(sbn.packageName, app, sender, extras)

            val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            if (text.isBlank()) return

            val key = sbn.packageName + "|" + sender + "|" + text
            if (!seen.add(key)) return
            if (seen.size > 200) seen.remove(seen.first())

            // A notification shows only the incoming message, so there is no earlier message of hers here.
            val result = ContextEngine.assess(model, text, "")
            if (result.severity == Severity.NONE) return

            val caseId = AlertStore.add(
                applicationContext,
                AlertItem(System.currentTimeMillis(), app, sender, text, result.severity, result.reason)
            )
            showAlertNotification(applicationContext, result.severity, app, caseId, result.reason)
        } catch (e: Exception) {
            // Never crash the listener because of one odd notification.
        }
    }

    /** Image Shield for notifications: some apps show a picture preview, and that picture is checked on the phone. */
    private fun checkPicture(pkg: String, app: String, sender: String, extras: Bundle) {
        val bitmap = pictureFrom(extras) ?: return
        if (bitmap.width < 96 || bitmap.height < 96) return
        val key = "IMG|$pkg|$sender|${bitmap.width}x${bitmap.height}|${bitmap.generationId}"
        if (!seen.add(key)) return

        worker.execute {
            try {
                val score = ImageShield.explicitScore(applicationContext, bitmap)
                val severity = ImageShield.severity(score)
                if (severity == Severity.NONE) return@execute
                val reason = ImageShield.reason(score)
                val caseId = AlertStore.add(
                    applicationContext,
                    AlertItem(
                        System.currentTimeMillis(), app, sender,
                        "সম্ভাব্য আপত্তিকর ছবি (ছবিটি সংরক্ষিত হয়নি)",
                        severity, reason
                    )
                )
                showAlertNotification(applicationContext, severity, app, caseId, reason)
            } catch (e: Exception) {
                // Skip this picture.
            }
        }
    }

    private fun pictureFrom(extras: Bundle): Bitmap? {
        @Suppress("DEPRECATION")
        val value: Any? = extras.get(Notification.EXTRA_PICTURE)
            ?: (if (Build.VERSION.SDK_INT >= 31) extras.get(Notification.EXTRA_PICTURE_ICON) else null)
        return when (value) {
            is Bitmap -> value
            is Icon -> value.loadDrawable(applicationContext)?.toBitmap()
            else -> null
        }
    }
}
