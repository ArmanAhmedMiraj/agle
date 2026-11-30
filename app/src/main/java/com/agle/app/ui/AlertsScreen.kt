package com.agle.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.agle.app.R
import com.agle.app.ai.AgleTextModel
import com.agle.app.ai.ContextEngine
import com.agle.app.ai.Severity
import com.agle.app.guard.AlertItem
import com.agle.app.guard.AlertStore
import com.agle.app.guard.showAlertNotification
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertsScreen() {
    val context = LocalContext.current
    var listenerOn by remember { mutableStateOf(false) }
    var notifOn by remember { mutableStateOf(true) }

    fun refresh() {
        listenerOn = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        notifOn = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    // Re-check the permissions every time the user comes back from Settings.
    DisposableEffect(Unit) {
        val owner = context as ComponentActivity
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        owner.lifecycle.addObserver(observer)
        refresh()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }

    ScreenColumn {
        Title(
            "সতর্কতা",
            "WhatsApp, Messenger, Facebook, Instagram, Telegram, imo, SMS সহ জনপ্রিয় সব প্ল্যাটফর্মের নোটিফিকেশন ফোনেই পরীক্ষা হয়। প্রতিটি সতর্কতা এনক্রিপ্ট করে শুধু এই ফোনে কেস হিসেবে সংরক্ষিত হয়।"
        )

        AgleCard {
            Text(
                if (listenerOn) "✓ নোটিফিকেশন পড়ার অনুমতি চালু" else "নোটিফিকেশন পড়ার অনুমতি বন্ধ",
                fontWeight = FontWeight.Bold, color = AgleColors.Aubergine
            )
            Text("Settings-এ গিয়ে \"আগলে\" চালু করুন।", fontSize = 13.sp, color = AgleColors.Muted)
            if (!listenerOn) {
                PrimaryButton("অনুমতি দিন") {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
        }

        AgleCard {
            Text(
                if (notifOn) "✓ সতর্কতা দেখানোর অনুমতি চালু" else "সতর্কতা দেখানোর অনুমতি বন্ধ",
                fontWeight = FontWeight.Bold, color = AgleColors.Aubergine
            )
            if (!notifOn) {
                PrimaryButton("অনুমতি দিন") { askNotif.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }

        SecondaryButton("পরীক্ষামূলক সতর্কতা পাঠান") {
            val model = AgleTextModel.load(context)
            val sample = "reply na dile tor chobi sobaike pathiye dibo"
            val r = ContextEngine.assess(model, sample, "")
            AlertStore.add(
                context,
                AlertItem(System.currentTimeMillis(), "পরীক্ষা", "Test", sample, r.severity, r.reason)
            )
            showAlertNotification(context, r.severity)
        }

        if (AlertStore.alerts.isEmpty()) {
            AnannaSays(R.drawable.ananna_thumb, "এখনও কোনো ঝুঁকিপূর্ণ বার্তা পাইনি। পেলে এখানে জানাব।")
        } else {
            AlertStore.alerts.forEach { AlertCard(it) }
        }
    }
}

@Composable
private fun AlertCard(a: AlertItem) {
    val tone = when (a.severity) {
        Severity.CRITICAL -> Color(0xFFFDE6EE)
        Severity.HIGH -> Color(0xFFFFF4DE)
        else -> Color(0xFFF3ECFA)
    }
    val whenText = SimpleDateFormat("hh:mm a, dd MMM", Locale.ENGLISH).format(Date(a.time))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tone)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("${a.severity.bangla} · ${a.severity.english}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AgleColors.Aubergine)
        Text("${a.app} · ${a.sender} · $whenText", fontSize = 12.sp, color = AgleColors.Muted)
        if (a.caseId.isNotEmpty()) {
            Text("কেস ${a.caseId}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgleColors.Violet)
        }
        Text(a.text, fontSize = 14.sp, color = AgleColors.Aubergine)
        Text(a.reason, fontSize = 13.sp, color = AgleColors.Muted)
    }
}
