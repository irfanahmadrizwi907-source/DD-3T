package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.ui.Dd3tPedalScreen
import com.example.ui.theme.Dd3tTheme
import com.example.viewmodel.Dd3tViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: Dd3tViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )
        setContent {
            Dd3tTheme {
                Dd3tPedalScreen(viewModel = viewModel)
            }
        }
    }
}
