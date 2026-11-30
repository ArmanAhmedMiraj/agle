package com.agle.app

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.agle.app.ui.AgleColors
import com.agle.app.ui.AppsPinScreen
import com.agle.app.ui.CheckMessageScreen
import com.agle.app.ui.ConsentScreen
import com.agle.app.ui.HelpScreen
import com.agle.app.ui.HomeScreen
import com.agle.app.ui.TopBar
import com.agle.app.ui.WelcomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AgleApp(onExit = { finishAndRemoveTask() })
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun AgleApp(onExit: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf("welcome") }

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
                    "home" -> HomeScreen(onCheck = { screen = "check" }, onHelp = { screen = "help" })
                    "check" -> CheckMessageScreen()
                    "help" -> HelpScreen()
                }
            }
        }
    }
}