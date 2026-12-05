package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.StickersNavHost
import com.example.ui.theme.StickersConAudioTheme
import com.example.viewmodel.MainViewModel

/**
 * Actividad principal de «Stickers con Audio» (LM Produce).
 * Habilita modo borde-a-borde oscuro y monta el grafo de navegación Compose.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            StickersConAudioTheme {
                val mainViewModel: MainViewModel = viewModel()
                StickersNavHost(viewModel = mainViewModel)
            }
        }
    }
}
