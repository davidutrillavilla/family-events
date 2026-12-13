package com.dutrilla.familyevents

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dutrilla.familyevents.model.eventosDePrueba
import com.dutrilla.familyevents.ui.EventListScreen
import com.dutrilla.familyevents.ui.LoginScreen
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FamilyEventsTheme {
                var logueado by rememberSaveable { mutableStateOf(false) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (logueado) {
                        EventListScreen(
                            eventos = eventosDePrueba,
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        // Validación de prueba: hasta la etapa 4 (Firebase) entra cualquiera
                        LoginScreen(
                            onLogin = { _, _ -> logueado = true },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
