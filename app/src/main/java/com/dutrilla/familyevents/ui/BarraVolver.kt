package com.dutrilla.familyevents.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.dutrilla.familyevents.R

/**
 * Pantalla secundaria: barra superior con flecha ← y título, y debajo el contenido.
 * El contenido recibe un Modifier para ocupar el resto de la altura.
 */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar
@Composable
fun ConBarraVolver(
    titulo: String,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable (Modifier) -> Unit
) {
    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(titulo) },
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_flecha_volver), contentDescription = "Volver")
                }
            },
            // El Scaffold de MainActivity ya deja hueco para la barra de estado
            windowInsets = WindowInsets(0)
        )
        contenido(Modifier.weight(1f))
    }
}
