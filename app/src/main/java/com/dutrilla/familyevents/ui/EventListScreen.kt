package com.dutrilla.familyevents.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.eventosDePrueba
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme

@Composable
fun EventListScreen(
    eventos: List<Evento>,
    onNuevo: () -> Unit,
    onEventoClick: (id: String) -> Unit,
    onSalir: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Cabecera: título y botón para cerrar sesión
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Eventos",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSalir) { Text("Salir") }
        }
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        ListaConBotonNuevo(eventos, onNuevo, onEventoClick, Modifier.weight(1f))
    }
}

@Composable
private fun ListaConBotonNuevo(
    eventos: List<Evento>,
    onNuevo: () -> Unit,
    onEventoClick: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (eventos.isEmpty()) {
            Text(
                "Todavía no hay eventos. Pulsa + para crear el primero.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.Center).padding(32.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Margen inferior extra para que el botón + no tape la última tarjeta
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(eventos, key = { it.id }) { evento ->
                EventoItem(evento, onClick = { onEventoClick(evento.id) })
            }
        }
        FloatingActionButton(
            onClick = onNuevo,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Text("+", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
fun EventoItem(evento: Evento, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(evento.titulo, style = MaterialTheme.typography.titleMedium)
            Text(resumenDias(evento), style = MaterialTheme.typography.bodyMedium)
            evento.descripcion?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * "4 y 27 – 30 de diciembre de 2026 · 5 días".
 * Los eventos antiguos no tienen la lista de días: se muestra su rango.
 */
fun resumenDias(evento: Evento): String {
    if (evento.dias.isEmpty()) return textoRango(evento.fechaInicio, evento.fechaFin)
    val texto = textoDias(evento.dias)
    return if (evento.dias.size > 1) "$texto · ${evento.dias.size} días" else texto
}

@Preview(showBackground = true)
@Composable
fun EventListScreenPreview() {
    FamilyEventsTheme { EventListScreen(eventosDePrueba, onNuevo = {}, onEventoClick = {}, onSalir = {}) }
}
