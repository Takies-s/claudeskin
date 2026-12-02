package com.claudeskin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.claudeskin.app.theme.ClaudeTheme
import com.claudeskin.app.ui.ClaudeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClaudeTheme {
                ClaudeApp()
            }
        }
    }
}
