package com.agle.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image

object AgleColors {
    val Aubergine = Color(0xFF2E1247)
    val Violet = Color(0xFF5A2E91)
    val VioletLight = Color(0xFF7A4BB5)
    val Rose = Color(0xFFC7366F)
    val RoseLight = Color(0xFFE0588A)
    val RoseDark = Color(0xFFA81E52)
    val Blush = Color(0xFFFCE4EE)
    val Lilac = Color(0xFFF1E6F7)
    val Ivory = Color(0xFFFFF8F5)
    val Muted = Color(0xFF5E4A6B)
    val Line = Color(0xFFD9C6E6)
    val Background = Brush.verticalGradient(listOf(Color(0xFFFFF6F4), Color(0xFFF7EAF5), Color(0xFFEEE1F6)))
    val PrimaryGradient = Brush.horizontalGradient(listOf(VioletLight, Aubergine))
    val RoseGradient = Brush.horizontalGradient(listOf(RoseLight, RoseDark))
}

/** Big violet gradient button. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, rose: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .background(if (rose) AgleColors.RoseGradient else AgleColors.PrimaryGradient, RoundedCornerShape(16.dp))
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

/** White outlined button. */
@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF4A2470)),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, AgleColors.Line),
        modifier = modifier.fillMaxWidth().height(52.dp)
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** White rounded card with soft shadow. */
@Composable
fun AgleCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

/** Ananna's round photo with a pink speech bubble. */
@Composable
fun AnannaSays(photo: Int, text: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(
            painter = painterResource(photo),
            contentDescription = "অনন্যা",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(2.dp, Color.White, CircleShape)
        )
        Text(
            text,
            fontSize = 14.sp,
            color = Color(0xFF5A1E3A),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(AgleColors.Blush)
                .border(1.dp, Color(0xFFF5C2D6), RoundedCornerShape(18.dp))
                .padding(12.dp)
        )
    }
}