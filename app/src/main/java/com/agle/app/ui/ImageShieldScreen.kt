package com.agle.app.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agle.app.R
import com.agle.app.ai.ImageShield
import com.agle.app.ai.Severity
import com.agle.app.guard.AlertItem
import com.agle.app.guard.AlertStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ImageShieldScreen(initialUri: Uri?, onHelp: () -> Unit) {
    val context = LocalContext.current
    var uri by remember(initialUri) { mutableStateOf(initialUri) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var score by remember { mutableStateOf<Float?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked != null) uri = picked
    }

    // The picture is checked on the phone, in the background. It is never uploaded or saved.
    LaunchedEffect(uri) {
        val u = uri ?: return@LaunchedEffect
        busy = true
        failed = false
        reveal = false
        answer = ""
        score = null
        try {
            val result = withContext(Dispatchers.Default) {
                val bmp = ImageShield.loadBitmap(context, u) ?: throw IllegalStateException("no image")
                Triple(bmp, ImageShield.blurredPreview(bmp), ImageShield.explicitScore(context, bmp))
            }
            bitmap = result.first
            preview = result.second
            score = result.third
        } catch (e: Exception) {
            failed = true
            bitmap = null
            preview = null
        }
        busy = false
    }

    ScreenColumn {
        Title(
            "Image Shield · ছবি পরীক্ষা",
            "ছবি শুধু আপনার ফোনেই পরীক্ষা হয়। কোথাও পাঠানো বা সংরক্ষণ করা হয় না। আপত্তিকর মনে হলে ছবিটি ঝাপসা দেখানো হয়।"
        )
        AnannaSays(
            R.drawable.ananna_smile,
            "চ্যাটে কোনো ছবি চেপে ধরে \"শেয়ার\" দিয়ে আগলে বেছে নিন, অথবা নিচের বোতামে গ্যালারি থেকে বাছুন।"
        )
        PrimaryButton("গ্যালারি থেকে ছবি বাছুন") { picker.launch("image/*") }

        if (busy) Text("পরীক্ষা হচ্ছে…", color = AgleColors.Muted)
        if (failed) Text("ছবিটি পড়া যায়নি। অন্য ছবি বেছে নিন।", color = AgleColors.Rose)

        val bmp = bitmap
        val pv = preview
        val s = score
        if (bmp != null && pv != null && s != null) {
            val severity = ImageShield.severity(s)

            AgleCard {
                Image(
                    bitmap = (if (reveal) bmp else pv).asImageBitmap(),
                    contentDescription = "ছবির প্রিভিউ",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)
                )
                if (severity != Severity.NONE) {
                    SecondaryButton(if (reveal) "আবার ঝাপসা করুন" else "ছবি দেখুন (সাবধানে)") { reveal = !reveal }
                }
            }

            if (severity == Severity.NONE) {
                AgleCard {
                    Text("আপত্তিকর কিছু পাওয়া যায়নি", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
                    Text(
                        "মডেল ভুলও করতে পারে। ছবিটি অস্বস্তিকর লাগলে আপনার অনুভূতিই আসল।",
                        fontSize = 13.sp, color = AgleColors.Muted
                    )
                }
            } else {
                AgleCard {
                    Text(
                        "${severity.bangla} · ${severity.english}",
                        fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AgleColors.Rose
                    )
                    Text(ImageShield.reason(s), fontSize = 13.sp, color = AgleColors.Muted)

                    when (answer) {
                        "" -> {
                            Text("আপনি কি এই ছবিটি চেয়েছিলেন?", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
                            PrimaryButton("না, চাইনি", rose = true) {
                                AlertStore.add(
                                    context,
                                    AlertItem(
                                        System.currentTimeMillis(), "Image Shield", "",
                                        "সম্ভাব্য আপত্তিকর ছবি (ছবিটি সংরক্ষিত হয়নি)",
                                        severity, ImageShield.reason(s)
                                    )
                                )
                                answer = "unwanted"
                            }
                            SecondaryButton("হ্যাঁ, আমি চেয়েছি") { answer = "wanted" }
                        }
                        "unwanted" -> {
                            Text(
                                "কেস হিসেবে সংরক্ষিত হয়েছে (ছবি ছাড়া, এনক্রিপ্টেড)। কিছুই নিজে থেকে রিপোর্ট হয়নি। এখন কী করবেন, আপনি ঠিক করবেন।",
                                fontSize = 13.sp, color = AgleColors.Aubergine
                            )
                            PrimaryButton("সাহায্য নিন", onClick = onHelp)
                        }
                        else -> {
                            Text(
                                "ঠিক আছে, কিছু সংরক্ষিত হয়নি। মনে রাখবেন, ছবি পাঠানোর পর কেউ ভয় দেখালে বা চাপ দিলে সেটা কখনও সম্মতি নয়।",
                                fontSize = 13.sp, color = AgleColors.Aubergine
                            )
                        }
                    }
                }
            }
        }
    }
}
