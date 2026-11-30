package com.agle.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.agle.app.R
import com.agle.app.ai.Severity
import com.agle.app.data.CaseRecord
import com.agle.app.data.CaseStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CasesScreen(onHelp: () -> Unit, onProof: () -> Unit) {
    val context = LocalContext.current
    var confirmWipe by remember { mutableStateOf(false) }
    val cases = CaseStore.cases
    val masterIds = cases.mapNotNull { it.masterId }.distinct().sorted()

    ScreenColumn {
        Title(
            "আমার কেস",
            "সব কেস এনক্রিপ্ট করা অবস্থায় শুধু এই ফোনে থাকে। কিছুই নিজে থেকে রিপোর্ট হয় না।"
        )

        if (cases.isEmpty()) {
            AnannaSays(R.drawable.ananna_thumb, "এখনও কোনো কেস নেই। ঝুঁকিপূর্ণ বার্তা এলে নিজে থেকে এখানে সংরক্ষিত হবে।")
        }

        masterIds.forEach { mid ->
            val group = cases.filter { it.masterId == mid }
            AgleCard {
                Text("$mid · মাস্টার কেস", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
                Text(
                    "${group.first().app} · ${group.first().sender} · ${group.size}টি কেস",
                    fontSize = 13.sp, color = AgleColors.Muted
                )
                Text(group.joinToString(", ") { it.id }, fontSize = 12.sp, color = AgleColors.Violet)
                Text(
                    "একই ব্যক্তির একাধিক ঘটনা একসাথে জুড়ে রাখা হয়েছে।",
                    fontSize = 12.sp, color = AgleColors.Muted
                )
            }
        }

        cases.forEach { CaseCard(it) }

        PrimaryButton("প্রমাণ সংগ্রহ (স্ক্রিনশট ও রেকর্ডিং)", onClick = onProof)

        if (cases.isNotEmpty()) {
            SecondaryButton("সাহায্য নিন", onClick = onHelp)
            SecondaryButton(
                if (confirmWipe) "নিশ্চিত? আবার চাপলে সব কেস মুছে যাবে" else "সব কেস মুছুন"
            ) {
                if (confirmWipe) {
                    CaseStore.wipe(context)
                    confirmWipe = false
                } else {
                    confirmWipe = true
                }
            }
        }
    }
}

@Composable
private fun CaseCard(c: CaseRecord) {
    val severity = runCatching { Severity.valueOf(c.severity) }.getOrDefault(Severity.MEDIUM)
    val tone = when (severity) {
        Severity.CRITICAL -> Color(0xFFFDE6EE)
        Severity.HIGH -> Color(0xFFFFF4DE)
        else -> Color(0xFFF3ECFA)
    }
    val whenText = SimpleDateFormat("hh:mm a, dd MMM yyyy", Locale.ENGLISH).format(Date(c.time))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tone)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            c.id + (c.masterId?.let { " · $it" } ?: ""),
            fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AgleColors.Aubergine
        )
        Text("${severity.bangla} · ${severity.english}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgleColors.Rose)
        Text("${c.app} · ${c.sender} · $whenText", fontSize = 12.sp, color = AgleColors.Muted)
        Text(c.text, fontSize = 14.sp, color = AgleColors.Aubergine)
        Text(c.reason, fontSize = 13.sp, color = AgleColors.Muted)
    }
}
