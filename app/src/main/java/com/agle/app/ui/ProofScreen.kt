package com.agle.app.ui

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.agle.app.R
import com.agle.app.data.CaseStore
import com.agle.app.proof.ProofFile
import com.agle.app.proof.ProofService
import com.agle.app.proof.ProofState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProofScreen() {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf("NOCASE") }
    var notifOk by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf("") }

    fun checkNotifPermission() {
        notifOk = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        ProofState.refresh(context)
        checkNotifPermission()
    }

    // Android shows its own "start recording or casting" box every session. That is the user's consent.
    val captureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val intent = Intent(context, ProofService::class.java)
                .setAction(ProofService.ACTION_START)
                .putExtra("code", result.resultCode)
                .putExtra("data", data)
                .putExtra("case", chosen)
            ContextCompat.startForegroundService(context, intent)
        }
    }
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifOk = granted
    }

    fun start() {
        if (!notifOk) {
            askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val manager = context.getSystemService(MediaProjectionManager::class.java)
            captureLauncher.launch(manager.createScreenCaptureIntent())
        }
    }

    ScreenColumn {
        Title(
            "প্রমাণ সংগ্রহ",
            "সময়সহ স্ক্রিনশট ও স্ক্রিন রেকর্ডিং। প্রতিবার আপনার অনুমতি নিয়ে চালু হয়, আর চলার সময় একটি নোটিফিকেশন দেখা যায়।"
        )

        AgleCard {
            Text("কোন কেসের প্রমাণ?", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
            val options = listOf("NOCASE") + CaseStore.cases.map { it.id }
            options.forEach { id ->
                Row(Modifier.fillMaxWidth().clickable { chosen = id }) {
                    Text(
                        (if (chosen == id) "●  " else "○  ") + (if (id == "NOCASE") "কেস ছাড়া" else id),
                        fontSize = 14.sp, color = AgleColors.Aubergine
                    )
                }
            }
        }

        if (ProofState.active.value) {
            AgleCard {
                Text(
                    if (ProofState.recording.value) "● রেকর্ডিং চলছে" else "✓ প্রমাণ সংগ্রহ চালু",
                    fontWeight = FontWeight.Bold, color = AgleColors.Rose
                )
                Text(
                    "এখন আপনার চ্যাট অ্যাপে যান। ওপরের নোটিফিকেশনের বোতাম দিয়ে স্ক্রিনশট নিন বা রেকর্ডিং শুরু করুন।",
                    fontSize = 13.sp, color = AgleColors.Muted
                )
                SecondaryButton("স্ক্রিনশট নিন") { ProofService.send(context, ProofService.ACTION_SHOT) }
                if (ProofState.recording.value) {
                    SecondaryButton("রেকর্ডিং বন্ধ করুন") { ProofService.send(context, ProofService.ACTION_REC_STOP) }
                } else {
                    SecondaryButton("রেকর্ডিং শুরু করুন") { ProofService.send(context, ProofService.ACTION_REC_START) }
                }
                PrimaryButton("শেষ করুন", rose = true) { ProofService.send(context, ProofService.ACTION_STOP) }
            }
        } else {
            PrimaryButton("প্রমাণ সংগ্রহ শুরু করুন") { start() }
            Text(
                "শুধু আপনি নিজে চালু করলেই কাজ করে। স্ক্রিন লক করলে রেকর্ডিং বন্ধ হয়ে যেতে পারে।",
                fontSize = 12.sp, color = AgleColors.Muted
            )
        }

        if (info.isNotEmpty()) Text(info, fontSize = 13.sp, color = AgleColors.Violet)

        Text("সংরক্ষিত প্রমাণ", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
        if (ProofState.files.isEmpty()) {
            AnannaSays(R.drawable.ananna_listen, "এখনও কোনো প্রমাণ নেই। দরকার হলে আমি এক ধাপ করে সাহায্য করব।")
        }
        ProofState.files.forEach { f ->
            ProofCard(
                f,
                onExport = { info = if (exportProof(context, f)) "গ্যালারিতে সংরক্ষিত হয়েছে (Agle ফোল্ডার)।" else "গ্যালারিতে সংরক্ষণ করা যায়নি।" },
                onDelete = {
                    File(f.path).delete()
                    ProofState.refresh(context)
                }
            )
        }
        AgleCard {
            Text(
                "প্রমাণ এই অ্যাপের গোপন ফোল্ডারে থাকে, অন্য অ্যাপ দেখতে পারে না। গ্যালারিতে সংরক্ষণ করলে অন্য অ্যাপও দেখতে পারবে, তাই পুলিশকে দেওয়ার পর মুছে ফেলুন।",
                fontSize = 12.sp, color = AgleColors.Muted
            )
        }
    }
}

@Composable
private fun ProofCard(f: ProofFile, onExport: () -> Unit, onDelete: () -> Unit) {
    val whenText = SimpleDateFormat("hh:mm:ss a, dd MMM yyyy", Locale.ENGLISH).format(Date(f.time))
    AgleCard {
        Text(
            (if (f.isVideo) "🎥 রেকর্ডিং" else "🖼 স্ক্রিনশট") + " · " + (if (f.caseId == "NOCASE") "কেস ছাড়া" else f.caseId),
            fontWeight = FontWeight.Bold, color = AgleColors.Aubergine
        )
        Text(whenText, fontSize = 12.sp, color = AgleColors.Muted)
        SecondaryButton("গ্যালারিতে সংরক্ষণ করুন", onClick = onExport)
        SecondaryButton("মুছে ফেলুন", onClick = onDelete)
    }
}

/** Copies one proof file to the phone's Pictures/Agle or Movies/Agle folder, so it can be shown to the police. */
private fun exportProof(context: Context, f: ProofFile): Boolean {
    return try {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, f.name)
            put(MediaStore.MediaColumns.MIME_TYPE, if (f.isVideo) "video/mp4" else "image/png")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, if (f.isVideo) "Movies/Agle" else "Pictures/Agle")
            }
        }
        val collection = if (f.isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val uri = context.contentResolver.insert(collection, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            File(f.path).inputStream().use { it.copyTo(out) }
        } ?: return false
        true
    } catch (e: Exception) {
        false
    }
}
