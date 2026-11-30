package com.agle.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.agle.app.R

private fun launch(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // No app can handle this on the phone. Nothing to do.
    }
}

@Composable
private fun Step(number: String, title: String, body: String, content: @Composable ColumnScope.() -> Unit = {}) {
    AgleCard {
        Text("ধাপ $number · $title", fontWeight = FontWeight.Bold, color = AgleColors.Aubergine)
        Text(body, fontSize = 13.sp, color = AgleColors.Muted)
        content()
    }
}

@Composable
fun GuideScreen(onProof: () -> Unit) {
    val context = LocalContext.current
    fun dial(number: String) = launch(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    fun open(url: String) = launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    fun mail(address: String) = launch(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")))

    ScreenColumn {
        Title("ধাপে ধাপে সাহায্য", "আপনার গতিতে এক ধাপ করে এগোন। যেকোনো ধাপে থামতে পারেন।")
        AnannaSays(R.drawable.ananna_listen, "আপনি একা নন। আমি সঙ্গে আছি। আগে নিজের নিরাপত্তা, তারপর বাকি সব।")

        Step("১", "নিরাপত্তা", "এখনই বিপদে থাকলে আগে জরুরি সেবায় কল করুন।") {
            PrimaryButton("৯৯৯-এ কল করুন", rose = true) { dial("999") }
        }

        Step("২", "প্রমাণ রাখুন", "কিছু মুছবেন বা ব্লক করবেন না, আগে প্রমাণ নিন। সময়সহ স্ক্রিনশট ও রেকর্ডিং রাখুন।") {
            PrimaryButton("প্রমাণ সংগ্রহ খুলুন", onClick = onProof)
        }

        Step("৩", "সাহায্য চান", "সরকারি সহায়তায় যোগাযোগ করুন। পুলিশের সাইবার সাপোর্টে ইমেইল বা ফেসবুক পেজেও জানাতে পারেন।") {
            PrimaryButton("১০৯-এ কল করুন (নারী ও শিশু সহায়তা)") { dial("109") }
            SecondaryButton("PCSW: 01320000888") { dial("01320000888") }
            SecondaryButton("ইমেইল: cybersupport.women@police.gov.bd") { mail("cybersupport.women@police.gov.bd") }
            SecondaryButton("PCSW ফেসবুক পেজ") { open("https://www.facebook.com/PCSW.PHQ") }
        }

        Step("৪", "ছবি ছড়ানো ঠেকান", "ব্যক্তিগত ছবি ছড়ানোর ভয় থাকলে এই সেবাগুলো ছবির ডিজিটাল চিহ্ন দিয়ে ছড়ানো আটকাতে সাহায্য করে।") {
            SecondaryButton("১৮ বছর বা তার বেশি: StopNCII.org") { open("https://stopncii.org") }
            SecondaryButton("১৮ বছরের কম: Take It Down") { open("https://takeitdown.ncmec.org") }
        }

        Step("৫", "ব্লক ও রিপোর্ট", "প্রমাণ রাখার পরেই অ্যাপের ভেতরে ব্যবহারকারীকে ব্লক করুন ও রিপোর্ট করুন। মোবাইল অপারেটর বা BTRC-তে অভিযোগের নম্বর: ২৮৭২।")

        Step("৬", "ফলোআপ", "অভিযোগের তারিখ ও কেস আইডি লিখে রাখুন। কয়েক দিনেও সাড়া না পেলে আবার যোগাযোগ করুন। প্রয়োজনে আমরা আপনার সব কেস একসাথে (Master Case) দেখাতে সাহায্য করব।")
    }
}
