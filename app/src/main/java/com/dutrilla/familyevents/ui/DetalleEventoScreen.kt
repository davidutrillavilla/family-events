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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Servicio
import com.dutrilla.familyevents.model.TipoServicio
import com.dutrilla.familyevents.model.eventosDePrueba
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate

/**
 * Detalle de un evento: datos generales, total y una tarjeta por día (ficha).
 * [fichas] es null mientras llegan de Firestore.
 * [nombres] traduce el email del encargado a su nombre (colección "miembros").
 */
@Composable
fun DetalleEventoScreen(
    evento: Evento,
    fichas: List<FichaFecha>?,
    nombres: Map<String, String>,
    onEditar: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Cabecera(evento, total = fichas?.sumOf { it.totalCentimos() }, onEditar = onEditar)
        }
        when {
            fichas == null -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            fichas.isEmpty() -> item { Text("Este evento no tiene días") }
            else -> items(fichas, key = { it.fecha.toString() }) { ficha ->
                TarjetaFicha(ficha, nombres)
            }
        }
    }
}

@Composable
private fun Cabecera(evento: Evento, total: Long?, onEditar: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                evento.titulo,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onEditar) { Text("Editar") }
        }
        Text(resumenDias(evento), style = MaterialTheme.typography.bodyMedium)
        evento.descripcion?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
        if (total != null) {
            Text(
                "Total: ${total.aTextoEuros()}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TarjetaFicha(ficha: FichaFecha, nombres: Map<String, String>, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row {
                Text(
                    ficha.fecha.textoFicha(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                val total = ficha.totalCentimos()
                if (total > 0) {
                    Text(total.aTextoEuros(), style = MaterialTheme.typography.titleMedium)
                }
            }
            TipoServicio.entries.forEach { tipo ->
                LineaServicio(tipo, ficha.servicio(tipo), nombres)
            }
        }
    }
}

/** "Vermú:  Bar Paco · David      30,00 €"  o  "Vermú:  —" si está vacío. */
@Composable
private fun LineaServicio(tipo: TipoServicio, servicio: Servicio, nombres: Map<String, String>) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text(
            "${tipo.nombre}: ",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        val partes = listOfNotNull(
            servicio.descripcion.ifBlank { null },
            servicio.encargado?.let { nombres[it.lowercase()] ?: it } // sin nombre: se muestra el email
        )
        Text(
            partes.joinToString(" · ").ifEmpty { "—" },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        servicio.precioCentimos?.let {
            Text(
                it.aTextoEuros(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 8.dp) // separa el precio del texto
            )
        }
    }
}

/** El servicio de un tipo dentro de la ficha. */
private fun FichaFecha.servicio(tipo: TipoServicio): Servicio = when (tipo) {
    TipoServicio.VERMU -> vermu
    TipoServicio.COMIDA -> comida
    TipoServicio.CENA -> cena
}

/** Suma de los precios de vermú, comida y cena (los vacíos cuentan 0). */
private fun FichaFecha.totalCentimos(): Long =
    listOf(vermu, comida, cena).sumOf { it.precioCentimos ?: 0L }

@Preview(showBackground = true)
@Composable
fun DetalleEventoScreenPreview() {
    val evento = eventosDePrueba[2]
    val fichas = listOf(
        FichaFecha(
            LocalDate.of(2026, 8, 3),
            vermu = Servicio("Bar Paco", "david@ejemplo.com", 3000),
            cena = Servicio("Pizzas en casa", "ana@ejemplo.com", 5000)
        ),
        FichaFecha(LocalDate.of(2026, 8, 4)),
        FichaFecha(LocalDate.of(2026, 8, 5), comida = Servicio("Paella", null, 8550))
    )
    FamilyEventsTheme {
        DetalleEventoScreen(
            evento = evento,
            fichas = fichas,
            nombres = mapOf("david@ejemplo.com" to "David", "ana@ejemplo.com" to "Ana"),
            onEditar = {}
        )
    }
}
