package com.agle.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.agle.app.data.CaseStore
import com.agle.app.ui.AgleColors
import com.agle.app.ui.AlertsScreen
import com.agle.app.ui.AppsPinScreen
import com.agle.app.ui.CasesScreen
import com.agle.app.ui.CheckMessageScreen
import com.agle.app.ui.ConsentScreen
import com.agle.app.ui.GuideScreen
import com.agle.app.ui.HomeScreen
import com.agle.app.ui.ImageShieldScreen
import com.agle.app.ui.ProofScreen
import com.agle.app.ui.TopBar
import com.agle.app.ui.WelcomeScreen

class MainActivity : ComponentActivity() {

    // Set when the user taps an Agle alert, so the app opens straight on the alerts screen.
    private val target = mutableStateOf<String?>(null)

    // Set when the user shares a picture to Agle from a chat or the gallery.
    private val sharedImage = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readIntent(intent)
        // Loads the encrypted cases from the phone.
        CaseStore.load(this)
        setContent {
            MaterialTheme {
                AgleApp(
                    onExit = { finishAndRemoveTask() },
                    openTarget = target.value,
                    onTargetHandled = { target.value = null },
                    sharedImage = sharedImage.value,
                    onSharedHandled = { sharedImage.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun readIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (uri != null) sharedImage.value = uri
        } else {
            target.value = intent.getStringExtra("open")
        }
    }
}

@androidx.compose.runtime.Composable
fun AgleApp(
    onExit: () -> Unit,
    openTarget: String?,
    onTargetHandled: () -> Unit,
    sharedImage: Uri?,
    onSharedHandled: () -> Unit
) {
    var screen by rememberSaveable { mutableStateOf("welcome") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(openTarget) {
        if (openTarget in listOf("alerts", "proof", "help", "cases")) {
            screen = openTarget!!
            onTargetHandled()
        }
    }

    // A picture shared from another app opens Image Shield straight away.
    LaunchedEffect(sharedImage) {
        if (sharedImage != null) {
            imageUri = sharedImage
            screen = "image"
            onSharedHandled()
        }
    }

    // Android back button: inner screens go back to Home, Home goes to Welcome.
    BackHandler(enabled = screen != "welcome") {
        screen = if (screen == "home") "welcome" else "home"
    }

    Box(Modifier.fillMaxSize().background(AgleColors.Background).statusBarsPadding()) {
        if (screen == "welcome") {
            WelcomeScreen(
                onStart = { screen = "consent" },
                onLater = { screen = "home" },
                onExit = onExit
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(onExit = onExit)
                when (screen) {
                    "consent" -> ConsentScreen(onNext = { screen = "apps" })
                    "apps" -> AppsPinScreen(onDone = { screen = "home" })
                    "home" -> HomeScreen(
                        onCheck = { screen = "check" },
                        onHelp = { screen = "help" },
                        onAlerts = { screen = "alerts" },
                        onCases = { screen = "cases" }
                    )
                    "check" -> CheckMessageScreen()
                    "help" -> GuideScreen(onProof = { screen = "proof" })
                    "alerts" -> AlertsScreen(onImage = { screen = "image" })
                    "cases" -> CasesScreen(onHelp = { screen = "help" }, onProof = { screen = "proof" })
                    "proof" -> ProofScreen()
                    "image" -> ImageShieldScreen(initialUri = imageUri, onHelp = { screen = "help" })
                }
            }
        }
    }
}
