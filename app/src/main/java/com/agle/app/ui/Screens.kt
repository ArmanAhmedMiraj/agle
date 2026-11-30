package com.agle.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agle.app.R
import com.agle.app.data.CaseStore
import com.agle.app.guard.AlertStore
import com.agle.app.guard.Platforms

/** Top bar used on every inner screen: logo on the left, quick exit on the right. */
@Composable
fun TopBar(onExit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(34.dp))
            Text("আগলে", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A2470))
        }
        QuickExit(onExit)
    }
}

/** Closes the app immediately and removes it from recent apps. */
@Composable
fun QuickExit(onExit: () -> Unit) {
    TextButton(
        onClick = onExit,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, AgleColors.Line, RoundedCornerShape(20.dp))
    ) {
        Text("✕  বের হোন", color = Color(0xFF4A2470), fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun WelcomeScreen(onStart: () -> Unit, onLater: () -> Unit, onExit: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painterResource(R.drawable.welcome_bg),
            contentDescription = "অনন্যা হাত নেড়ে স্বাগত জানাচ্ছেন",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(380.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF2F7EAF5), Color(0xFFF3E6F6))))
        )
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(40.dp))
                Text("আগলে", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A2470))
            }
            QuickExit(onExit)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("আমি অনন্যা", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
            Text(
                "আমি আগলে অ্যাপের গাইড, কোনো মানুষ নই। আপনি চাইলে এক ধাপ করে আপনার পাশে থাকব।",
                fontSize = 15.sp, color = AgleColors.Muted, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            PrimaryButton("শুরু করি", onClick = onStart)
            SecondaryButton("এখন না", onClick = onLater)
        }
    }
}

@Composable
internal fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
internal fun Title(text: String, sub: String? = null) {
    Text(text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
    if (sub != null) Text(sub, fontSize = 14.sp, color = AgleColors.Muted)
}

@Composable
private fun ToggleCard(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    AgleCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
                Text(sub, fontSize = 13.sp, color = AgleColors.Muted)
            }
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF6A3BAA))
            )
        }
    }
}

@Composable
fun ConsentScreen(onNext: () -> Unit) {
    val toggles = remember { mutableStateListOf(true, true, true, false) }
    ScreenColumn {
        Title("আপনার অনুমতি, আপনার নিয়ন্ত্রণ", "যা চালু করবেন, শুধু সেটুকুই কাজ করবে। সব বিশ্লেষণ ফোনেই হয়।")
        ToggleCard("বার্তার নোটিফিকেশন", "হুমকি ও হয়রানির শব্দ খোঁজে", toggles[0]) { toggles[0] = it }
        ToggleCard("Chat Guard", "স্ক্রিনে দেখা চ্যাট পরীক্ষা", toggles[1]) { toggles[1] = it }
        ToggleCard("Image Shield", "আপত্তিকর ছবি ঝাপসা করে", toggles[2]) { toggles[2] = it }
        ToggleCard("আমার বয়স ১৮-এর কম", "শিশু-সুরক্ষা নিয়ম চালু হবে", toggles[3]) { toggles[3] = it }
        AnannaSays(R.drawable.ananna_smile, "যখন খুশি বন্ধ করতে পারবেন। কিছুই নিজে থেকে রিপোর্ট হবে না।")
        PrimaryButton("পরের ধাপ", onClick = onNext)
    }
}

@Composable
fun AppsPinScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val picked = remember {
        mutableStateListOf<Boolean>().apply {
            val off = Platforms.disabled(context)
            Platforms.all.forEach { add(it.name !in off) }
        }
    }
    var pin by remember { mutableStateOf("") }
    ScreenColumn {
        Title("কোন প্ল্যাটফর্ম দেখব?", "যেগুলো বেছে নেবেন, শুধু সেগুলোর নোটিফিকেশন পরীক্ষা হবে।")
        AgleCard {
            Platforms.all.forEachIndexed { i, p ->
                Row(
                    Modifier.fillMaxWidth().clickable { picked[i] = !picked[i] },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(p.name, fontWeight = FontWeight.Bold, color = AgleColors.Aubergine, modifier = Modifier.weight(1f))
                    Checkbox(
                        checked = picked[i],
                        onCheckedChange = { picked[i] = it },
                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF6A3BAA))
                    )
                }
            }
        }
        Text("৪ সংখ্যার গোপন PIN দিন", color = AgleColors.Muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 7.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (i < pin.length) Color(0xFF6A3BAA) else Color.Transparent)
                        .border(2.dp, if (i < pin.length) Color(0xFF6A3BAA) else Color(0xFFC9B8D6), CircleShape)
                )
            }
        }
        val keys = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "", "০", "⌫")
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { k ->
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, if (k.isEmpty()) Color.Transparent else AgleColors.Line, CircleShape)
                            .clickable(enabled = k.isNotEmpty()) {
                                pin = if (k == "⌫") pin.dropLast(1) else if (pin.length < 4) pin + k else pin
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(k, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = AgleColors.Aubergine) }
                }
            }
        }
        PrimaryButton("চালু করুন") {
            Platforms.saveEnabled(context, Platforms.all.filterIndexed { i, _ -> picked[i] }.map { it.name }.toSet())
            onDone()
        }
    }
}

@Composable
fun HomeScreen(onCheck: () -> Unit, onHelp: () -> Unit, onAlerts: () -> Unit, onCases: () -> Unit) {
    val context = LocalContext.current
    ScreenColumn {
        Text("শুভ দিন", color = AgleColors.Muted)
        Title("আপনি সুরক্ষিত আছেন")
        AgleCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.guard), contentDescription = "Guard চালু", modifier = Modifier.size(150.dp))
                Text(
                    "Guard চালু · ${Platforms.enabledCount(context)}টি প্ল্যাটফর্ম",
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AgleColors.Violet,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFEFE4F8)).padding(horizontal = 12.dp, vertical = 4.dp)
                )
                Text("কোনো বার্তা সন্দেহজনক মনে হলে এখানে পরীক্ষা করুন।", color = AgleColors.Muted, textAlign = TextAlign.Center)
                PrimaryButton("বার্তা পরীক্ষা করুন", rose = true, onClick = onCheck)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("কেস", "${CaseStore.cases.size}টি · এনক্রিপ্টেড", Modifier.weight(1f), onCases)
            HomeTile(
                "Master Case",
                "${CaseStore.cases.mapNotNull { it.masterId }.distinct().size}টি",
                Modifier.weight(1f),
                onCases
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("সাহায্য", "৯৯৯ · ১০৯ · PCSW", Modifier.weight(1f), onHelp)
            HomeTile("সতর্কতা", "${AlertStore.alerts.size}টি · নোটিফিকেশন গার্ড", Modifier.weight(1f), onAlerts)
        }
    }
}

@Composable
private fun HomeTile(title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    AgleCard(modifier.clickable(onClick = onClick)) {
        Text(title, fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
        Text(sub, fontSize = 12.sp, color = AgleColors.Muted)
    }
}

@Composable
fun HelpScreen() {
    val context = LocalContext.current
    fun dial(number: String) {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }
    ScreenColumn {
        Title("ধাপে ধাপে সাহায্য", "নিরাপত্তা → প্রমাণ → সাহায্য → ব্লক ও রিপোর্ট → ফলোআপ")
        AgleCard {
            Text("তাৎক্ষণিক বিপদ", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
            Text("জাতীয় জরুরি সেবা", fontSize = 13.sp, color = AgleColors.Muted)
            PrimaryButton("৯৯৯-এ কল করুন", rose = true) { dial("999") }
        }
        AgleCard {
            Text("নারী ও শিশু সহায়তা", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
            Text("সরকারি হেল্পলাইন", fontSize = 13.sp, color = AgleColors.Muted)
            PrimaryButton("১০৯-এ কল করুন") { dial("109") }
        }
        AgleCard {
            Text("Police Cyber Support for Women", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
            Text("01320000888 · cybersupport.women@police.gov.bd", fontSize = 13.sp, color = AgleColors.Muted)
            PrimaryButton("PCSW-এ কল করুন") { dial("01320000888") }
        }
        AnannaSays(R.drawable.ananna_listen, "আপনি একা নন। যেকোনো ধাপে থামতে পারেন।")
    }
}
