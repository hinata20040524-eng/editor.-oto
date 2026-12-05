package com.nexus.animation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bridge = NexusCommandBridge(applicationContext)
        NexusBridgeRuntime.token = bridge.token
        bridge.start()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7C9CFF),
                    secondary = Color(0xFF67DCC2),
                    background = Color(0xFF10131B),
                    surface = Color(0xFF191E29)
                )
            ) {
                AnimationEditorScreen()
            }
        }
    }
}
