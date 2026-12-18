package com.dutrilla.familyevents.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.R
import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Gasto
import com.dutrilla.familyevents.model.Servicio
import com.dutrilla.familyevents.model.TipoServicio
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate

/** Un gasto mientras se edita: quién (email) y el importe como texto, tal como se escribe. */
private data class EdicionGasto(val email: String?, val importeTexto: String)

/** Lo que se está editando de un servicio: qué es y sus gastos. */
private data class EdicionServicio(
    val descripcion: String,
    val gastos: List<EdicionGasto>
)

private fun Servicio.aEdicion() = EdicionServicio(
    descripcion = descripcion,
    gastos = gastos.map { EdicionGasto(it.email, it.centimos.aTextoEditable()) }
)

/** Las filas sin persona ni importe no cuentan: se ignoran al guardar. */
private fun EdicionGasto.estaVacio() = email == null && importeTexto.isBlank()

/** Un gasto es válido si tiene persona y un importe bien escrito (y no vacío). */
private fun EdicionGasto.esValido() =
    email != null && importeTexto.isNotBlank() && esPrecioValido(importeTexto)

/**
 * Para que lo escrito no se pierda al girar el móvil (Compose no sabe guardar EdicionServicio).
 * Se guarda como una lista de textos: [descripcion, email1, importe1, email2, importe2, ...].
 */
private val SaverEdicion = listSaver<EdicionServicio, String>(
    save = { e -> listOf(e.descripcion) + e.gastos.flatMap { listOf(it.email.orEmpty(), it.importeTexto) } },
    restore = { lista ->
        EdicionServicio(
            descripcion = lista[0],
            gastos = lista.drop(1).chunked(2).map { (email, importe) -> EdicionGasto(email.ifEmpty { null }, importe) }
        )
    }
)

/**
 * Ficha de un día: vermú, comida, cena y otros, cada uno con qué es y lo que ha pagado cada persona.
 * [miembros]: email → nombre, para elegir quién paga.
 * [yo]: email del usuario con sesión; las filas de gasto nuevas lo proponen como pagador.
 * [onGuardar] recibe solo los servicios que han cambiado (puede estar vacío).
 */
@Composable
fun FichaScreen(
    ficha: FichaFecha,
    miembros: Map<String, String>,
    yo: String?,
    onGuardar: (cambios: Map<TipoServicio, Servicio>) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ediciones: Map<TipoServicio, MutableState<EdicionServicio>> = mapOf(
        TipoServicio.VERMU to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.vermu.aEdicion()) },
        TipoServicio.COMIDA to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.comida.aEdicion()) },
        TipoServicio.CENA to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.cena.aEdicion()) },
        TipoServicio.OTROS to rememberSaveable(stateSaver = SaverEdicion) { mutableStateOf(ficha.otros.aEdicion()) }
    )
    // Servicios con algún gasto mal rellenado (se marcan al pulsar Guardar)
    var conError by remember { mutableStateOf(emptySet<TipoServicio>()) }
    // Solo se proponen pagadores de la familia
    val yoMiembro = yo?.lowercase()?.takeIf { it in miembros }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding() // deja sitio al teclado: así el campo en el que escribes queda a la vista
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
                    "Qué hay y cuánto ha pagado cada uno",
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
                pagadorPropuesto = yoMiembro,
                conError = tipo in conError,
                onCambio = { nueva ->
                    estado.value = nueva
                    conError = conError - tipo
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
                    conError = ediciones
                        .filterValues { estado -> estado.value.gastos.any { !it.estaVacio() && !it.esValido() } }
                        .keys
                    if (conError.isEmpty()) {
                        val cambios = ediciones.mapValues { (_, estado) ->
                            val e = estado.value
                            Servicio(
                                descripcion = e.descripcion.trim(),
                                gastos = e.gastos
                                    .filterNot { it.estaVacio() }
                                    .map { Gasto(it.email, precioACentimos(it.importeTexto)!!) }
                                    .filter { it.centimos > 0 } // un gasto de 0 € no aporta nada
                            )
                        }.filter { (tipo, servicio) -> servicio != ficha.servicio(tipo) } // solo lo que cambió
                        onGuardar(cambios)
                    }
                }
            ) {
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
    pagadorPropuesto: String?,
    conError: Boolean,
    onCambio: (EdicionServicio) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            // Icono de color, nombre del servicio y total
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoServicio(tipo, tamano = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(tipo.nombre, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                // Total de lo ya bien escrito (se actualiza al teclear)
                val total = edicion.gastos.filter { it.esValido() }.sumOf { precioACentimos(it.importeTexto)!! }
                if (total > 0) {
                    Text(total.aTextoEuros(), style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = edicion.descripcion,
                onValueChange = { onCambio(edicion.copy(descripcion = it)) },
                label = { Text("Qué") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Una fila por gasto: quién y cuánto, y la X para quitarlo
            edicion.gastos.forEachIndexed { i, gasto ->
                // Sustituye el gasto i por otro y avisa del cambio (las listas son inmutables)
                fun cambiar(nuevo: EdicionGasto) =
                    onCambio(edicion.copy(gastos = edicion.gastos.toMutableList().also { it[i] = nuevo }))

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    SelectorPersona(
                        email = gasto.email,
                        miembros = miembros,
                        conError = conError && !gasto.estaVacio() && gasto.email == null,
                        onElegir = { cambiar(gasto.copy(email = it)) },
                        modifier = Modifier.weight(1.3f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = gasto.importeTexto,
                        onValueChange = { cambiar(gasto.copy(importeTexto = it)) },
                        label = { Text("Importe") },
                        suffix = { Text("€") },
                        isError = conError && !gasto.estaVacio() &&
                            (gasto.importeTexto.isBlank() || !esPrecioValido(gasto.importeTexto)),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onCambio(edicion.copy(gastos = edicion.gastos.filterIndexed { j, _ -> j != i })) },
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(painterResource(R.drawable.ic_cerrar), contentDescription = "Quitar gasto")
                    }
                }
            }
            if (conError) {
                Text(
                    "Cada gasto necesita quién paga y un importe, por ejemplo 12,50",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            TextButton(
                onClick = { onCambio(edicion.copy(gastos = edicion.gastos + EdicionGasto(pagadorPropuesto, ""))) },
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(painterResource(R.drawable.ic_anadir), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Añadir gasto")
            }
        }
    }
}

/** Desplegable para elegir quién ha pagado, entre los miembros de la familia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorPersona(
    email: String?,
    miembros: Map<String, String>,
    conError: Boolean,
    onElegir: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var abierto by remember { mutableStateOf(false) }
    // Si la persona ya no está en "miembros", se muestra su email
    val texto = email?.let { miembros[it.lowercase()] ?: it } ?: ""

    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            label = { Text("Quién") },
            isError = conError,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            miembros.forEach { (correo, nombre) ->
                DropdownMenuItem(
                    text = { Text(nombre) },
                    onClick = { onElegir(correo); abierto = false }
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
                cena = Servicio(
                    "Asado",
                    listOf(Gasto("david@ejemplo.com", 4500), Gasto("ana@ejemplo.com", 1250))
                )
            ),
            miembros = mapOf("david@ejemplo.com" to "David", "ana@ejemplo.com" to "Ana"),
            yo = "david@ejemplo.com",
            onGuardar = {},
            onCancelar = {}
        )
    }
}
