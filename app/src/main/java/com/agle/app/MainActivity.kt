package com.agle.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.agle.app.ai.AgleTextModel
import com.agle.app.ai.Assessment
import com.agle.app.ai.ContextEngine
import com.agle.app.ai.Severity

private val Violet = Color(0xFF5A2E91)
private val Aubergine = Color(0xFF2E1247)
private val Rose = Color(0xFFC7366F)
private val Ivory = Color(0xFFFFF8F5)
private val Muted = Color(0xFF5E4A6B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Ivory) {
                    CheckMessageScreen()
                }
            }
        }
    }
}

@Composable
fun CheckMessageScreen() {
    val context = LocalContext.current
    val model = remember { AgleTextModel.load(context) }
    val selfTest = remember {
        model.predict("reply na dile tor chobi sobaike pathiye dibo")["threat"] ?: 0.0
    }
    var previous by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Assessment?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("আগলে", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Violet)
        Text("বার্তা পরীক্ষা · on-device AI", fontSize = 16.sp, color = Aubergine)
        Text(
            "সব বিশ্লেষণ ফোনেই হয়। কোনো লেখা কোথাও পাঠানো হয় না।",
            fontSize = 13.sp, color = Muted
        )

        OutlinedTextField(
            value = previous,
            onValueChange = { previous = it },
            label = { Text("আপনার আগের বার্তা (ঐচ্ছিক)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("যে বার্তা এসেছে") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
        Button(
            onClick = { result = ContextEngine.assess(model, message, previous) },
            enabled = message.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = Violet),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("পরীক্ষা করুন", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        result?.let { ResultCard(it) }

        Spacer(Modifier.height(8.dp))
        Text(
            "Model agle_text_v1 · self-test threat = ${"%.2f".format(selfTest)} (expected 0.99)",
            fontSize = 11.sp, color = Muted
        )
    }
}

@Composable
fun ResultCard(a: Assessment) {
    val tone = when (a.severity) {
        Severity.NONE -> Color(0xFFEAF6EE)
        Severity.MEDIUM -> Color(0xFFF3ECFA)
        Severity.HIGH -> Color(0xFFFFF4DE)
        Severity.CRITICAL -> Color(0xFFFDE6EE)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tone)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "${a.severity.bangla} · ${a.severity.english}",
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Aubergine
        )
        Text(a.reason, fontSize = 14.sp, color = Aubergine)
        val names = mapOf("abuse" to "গালি/অপমান", "sexual" to "যৌন হয়রানি", "threat" to "হুমকি")
        for ((label, p) in a.probs) {
            ScoreBar(names[label] ?: label, p, a.flags[label] == true)
        }
    }
}

@Composable
fun ScoreBar(name: String, p: Double, flagged: Boolean) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, fontSize = 13.sp, color = Aubergine)
            Text("${(p * 100).toInt()}%", fontSize = 13.sp, color = if (flagged) Rose else Muted)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE9DDF0))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(p.toFloat().coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(if (flagged) Rose else Violet)
            )
        }
    }
}