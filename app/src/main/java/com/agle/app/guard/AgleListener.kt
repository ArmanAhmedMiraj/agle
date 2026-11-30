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

/** Shows Agle's own private alert. The message text is never put in the notification. */
fun showAlertNotification(context: android.content.Context, severity: Severity) {
    val nm = context.getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= 26) {
        nm.createNotificationChannel(
            NotificationChannel(ALERT_CHANNEL, "আগলে সতর্কতা", NotificationManager.IMPORTANCE_HIGH)
        )
    }
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) return

    val open = Intent(context, MainActivity::class.java).apply {
        putExtra("open", "alerts")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pending = PendingIntent.getActivity(
        context, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val n = NotificationCompat.Builder(context, ALERT_CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_warning)
        .setContentTitle("আগলে: সতর্কতা (${severity.bangla})")
        .setContentText("একটি বার্তায় ঝুঁকি পাওয়া গেছে। খুলে দেখুন।")
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setAutoCancel(true)
        .setContentIntent(pending)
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

            AlertStore.add(
                applicationContext,
                AlertItem(System.currentTimeMillis(), app, sender, text, result.severity, result.reason)
            )
            showAlertNotification(applicationContext, result.severity)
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
                AlertStore.add(
                    applicationContext,
                    AlertItem(
                        System.currentTimeMillis(), app, sender,
                        "সম্ভাব্য আপত্তিকর ছবি (ছবিটি সংরক্ষিত হয়নি)",
                        severity, ImageShield.reason(score)
                    )
                )
                showAlertNotification(applicationContext, severity)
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
