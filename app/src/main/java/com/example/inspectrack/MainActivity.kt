package com.example.inspectrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.inspectrack.presentation.navigation.AppNavHost
import com.example.inspectrack.presentation.theme.InspecTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as InspecTrackApp).container
        setContent {
            InspecTrackTheme {
                // Cada pantalla tiene su propio Scaffold, así que el NavHost va directo.
                AppNavHost(container = container)
            }
        }
    }
}
