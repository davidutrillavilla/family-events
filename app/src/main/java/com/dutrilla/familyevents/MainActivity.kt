package com.dutrilla.familyevents

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.dutrilla.familyevents.model.eventosDePrueba
import com.dutrilla.familyevents.ui.EventListScreen
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FamilyEventsTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    EventListScreen(
                        eventos = eventosDePrueba,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
