package com.dutrilla.familyevents.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Servicio
import com.dutrilla.familyevents.model.TipoServicio
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate

/** Lo que se está editando de un servicio. El precio va como texto, tal como se escribe. */
private data class EdicionServicio(
    val descripcion: String,
    val encargado: String?,
    val precioTexto: String
)

private fun Servicio.aEdicion() = EdicionServicio(
    descripcion = descripcion,
    encargado = encargado,
    precioTexto = precioCentimos?.aTextoEditable() ?: ""
)

/** Para que lo escrito no se pierda al girar el móvil (Compose no sabe guardar EdicionServicio). */
private val SaverEdicion = listSaver<EdicionServicio, String>(
    save = { listOf(it.descripcion, it.encargado.orEmpty(), it.precioTexto) },
    restore = { EdicionServicio(it[0], it[1].ifEmpty { null }, it[2]) }
)

/**
 * Ficha de un día: vermú, comida y cena, cada uno con qué es, encargado y precio total.
 * [miembros]: email → nombre, para el desplegable de encargado.
 * [onGuardar] recibe solo los servicios que han cambiado (puede estar vacío).
 */
@Composable
fun FichaScreen(
    ficha: FichaFecha,
    miembros: Map<String, String>,
    onGuardar: (cambios: Map<TipoServicio, Servicio>) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ediciones: Map<TipoServicio, MutableState<EdicionServicio>> = mapOf(
        TipoServicio.VERMU to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.vermu.aEdicion()) },
        TipoServicio.COMIDA to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.comida.aEdicion()) },
        TipoServicio.CENA to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.cena.aEdicion()) }
    )
    // Servicios con el precio mal escrito (se marcan al pulsar Guardar)
    var preciosConError by remember { mutableStateOf(emptySet<TipoServicio>()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera: hoja de calendario y el día
        Row(verticalAlignment = Alignment.CenterVertically) {
            InsigniaFecha(ficha.fecha, ancho = 64.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(ficha.fecha.textoFicha(), style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Qué hay, quién se encarga y cuánto cuesta",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        TipoServicio.entries.forEach { tipo ->
            val estado = ediciones.getValue(tipo)
            BloqueServicio(
                tipo = tipo,
                edicion = estado.value,
                miembros = miembros,
                precioConError = tipo in preciosConError,
                onCambio = { nueva ->
                    estado.value = nueva
                    preciosConError = preciosConError - tipo
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
        ) {
            TextButton(onClick = onCancelar, modifier = Modifier.height(52.dp)) { Text("Cancelar") }
            Button(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(52.dp),
                onClick = {
                preciosConError = ediciones
                    .filterValues { !esPrecioValido(it.value.precioTexto) }
                    .keys
                if (preciosConError.isEmpty()) {
                    val cambios = ediciones.mapValues { (_, estado) ->
                        val e = estado.value
                        Servicio(e.descripcion.trim(), e.encargado, precioACentimos(e.precioTexto))
                    }.filter { (tipo, servicio) -> servicio != ficha.servicio(tipo) } // solo lo que cambió
                    onGuardar(cambios)
                }
            }) {
                Text("Guardar", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun BloqueServicio(
    tipo: TipoServicio,
    edicion: EdicionServicio,
    miembros: Map<String, String>,
    precioConError: Boolean,
    onCambio: (EdicionServicio) -> Unit
) {

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            // Icono de color y nombre del servicio
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoServicio(tipo, tamano = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(tipo.nombre, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = edicion.descripcion,
                onValueChange = { onCambio(edicion.copy(descripcion = it)) },
                label = { Text("Qué") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SelectorEncargado(
                encargado = edicion.encargado,
                miembros = miembros,
                onElegir = { onCambio(edicion.copy(encargado = it)) }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = edicion.precioTexto,
                onValueChange = { onCambio(edicion.copy(precioTexto = it)) },
                label = { Text("Precio total") },
                suffix = { Text("€") },
                isError = precioConError,
                supportingText = if (precioConError) {
                    { Text("Escribe el precio así: 12,50") }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Desplegable con los miembros de la familia y "Sin asignar". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorEncargado(
    encargado: String?,
    miembros: Map<String, String>,
    onElegir: (String?) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    // Si el encargado ya no está en "miembros", se muestra su email
    val texto = encargado?.let { miembros[it.lowercase()] ?: it } ?: "Sin asignar"

    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            label = { Text("Encargado") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Sin asignar") },
                onClick = { onElegir(null); abierto = false }
            )
            miembros.forEach { (email, nombre) ->
                DropdownMenuItem(
                    text = { Text(nombre) },
                    onClick = { onElegir(email); abierto = false }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FichaScreenPreview() {
    FamilyEventsTheme {
        FichaScreen(
            ficha = FichaFecha(
                LocalDate.of(2026, 12, 13),
                cena = Servicio("De pescado", "david@ejemplo.com", 3000)
            ),
            miembros = mapOf("david@ejemplo.com" to "David", "ana@ejemplo.com" to "Ana"),
            onGuardar = {},
            onCancelar = {}
        )
    }
}
