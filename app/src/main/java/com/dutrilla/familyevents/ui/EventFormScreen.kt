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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate

/** Máximo de días por evento: evita crear cientos de fichas por un rango mal elegido. */
private const val MAX_DIAS = 31

/**
 * Compose no sabe guardar una List<LocalDate> al girar el móvil.
 * Este Saver la convierte en una lista de textos ISO (que sí sabe guardar) y al revés.
 */
private val SaverDias = Saver<List<LocalDate>, ArrayList<String>>(
    save = { dias -> ArrayList(dias.map { it.toString() }) },
    restore = { textos -> textos.map { LocalDate.parse(it) } }
)

/** Qué calendario está abierto. */
private enum class Calendario { NINGUNO, DIA, RANGO }

/**
 * Formulario de un evento. Con [eventoInicial] = null crea uno nuevo; con un evento, lo edita.
 * [diasIniciales] son los días (fichas) que ya tiene el evento; vacío si es nuevo.
 * No sabe nada del ViewModel ni de la navegación: solo avisa con onGuardar / onCancelar.
 */
@Composable
fun EventFormScreen(
    eventoInicial: Evento?,
    diasIniciales: List<LocalDate>,
    onGuardar: (titulo: String, descripcion: String?, dias: List<LocalDate>) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    // rememberSaveable: lo escrito no se pierde al girar el móvil
    var titulo by rememberSaveable { mutableStateOf(eventoInicial?.titulo ?: "") }
    var descripcion by rememberSaveable { mutableStateOf(eventoInicial?.descripcion ?: "") }
    var dias by rememberSaveable(stateSaver = SaverDias) { mutableStateOf(diasIniciales.sorted()) }

    var tituloError by rememberSaveable { mutableStateOf<String?>(null) }
    var diasError by rememberSaveable { mutableStateOf<String?>(null) }
    var calendario by rememberSaveable { mutableStateOf(Calendario.NINGUNO) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }

    /** Añade días sin repetir, ordenados, respetando el máximo. */
    fun anadirDias(nuevos: List<LocalDate>) {
        val resultado = (dias + nuevos).distinct().sorted()
        if (resultado.size > MAX_DIAS) {
            diasError = "Máximo $MAX_DIAS días por evento"
        } else {
            dias = resultado
            diasError = null
        }
    }

    // Días que tenía el evento y se han quitado: sus fichas se borrarán al guardar
    val diasQuitados = diasIniciales.filter { it !in dias }.sorted()

    fun guardar() {
        onGuardar(titulo.trim(), descripcion.trim().ifEmpty { null }, dias)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding() // deja sitio al teclado: así el campo en el que escribes queda a la vista
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        // El título "Nuevo evento" / "Editar evento" va en la barra superior
        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it; tituloError = null },
            label = { Text("Título") },
            isError = tituloError != null,
            supportingText = tituloError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción (opcional)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        // ---------- Días ----------
        Text("Días", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (dias.isEmpty()) {
            Text(
                "Todavía no hay días",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        dias.forEach { dia ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dia.textoFicha(), modifier = Modifier.weight(1f))
                TextButton(onClick = { dias = dias - dia }) { Text("✕") }
            }
            HorizontalDivider()
        }
        diasError?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { calendario = Calendario.DIA }) { Text("Añadir fecha") }
            OutlinedButton(onClick = { calendario = Calendario.RANGO }) { Text("Añadir varios días") }
        }
        Spacer(Modifier.height(24.dp))

        // ---------- Botones ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
        ) {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
            Button(onClick = {
                tituloError = if (titulo.isBlank()) "El título es obligatorio" else null
                if (dias.isEmpty()) diasError = "Añade al menos un día"
                if (tituloError == null && dias.isNotEmpty()) {
                    // Si se quitan días que ya existían, se pide confirmación antes de borrar
                    if (diasQuitados.isEmpty()) guardar() else confirmarBorrado = true
                }
            }) {
                Text("Guardar")
            }
        }
    }

    when (calendario) {
        Calendario.DIA -> SelectorDia(
            onElegir = { anadirDias(listOf(it)); calendario = Calendario.NINGUNO },
            onCerrar = { calendario = Calendario.NINGUNO }
        )
        Calendario.RANGO -> SelectorRango(
            onElegir = { inicio, fin -> anadirDias(diasEntre(inicio, fin)); calendario = Calendario.NINGUNO },
            onCerrar = { calendario = Calendario.NINGUNO }
        )
        Calendario.NINGUNO -> Unit
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Quitar días?") },
            text = {
                Text(
                    "Se borrarán las fichas de estos días, con todo lo que tengan:\n\n" +
                        diasQuitados.joinToString("\n") { it.textoFicha() }
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmarBorrado = false; guardar() }) { Text("Quitar y guardar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") }
            }
        )
    }
}

/** Todos los días desde [inicio] hasta [fin], ambos incluidos. */
private fun diasEntre(inicio: LocalDate, fin: LocalDate): List<LocalDate> =
    generateSequence(inicio) { it.plusDays(1) }
        .takeWhile { !it.isAfter(fin) }
        .take(MAX_DIAS + 1) // por seguridad; anadirDias avisa si se pasa
        .toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorDia(onElegir: (LocalDate) -> Unit, onCerrar: () -> Unit) {
    val estado = rememberDatePickerState(initialSelectedDateMillis = LocalDate.now().aMillisUtc())
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { onElegir(it.aLocalDateUtc()) }
            }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    ) {
        // Título y cabecera propios: los de Material siguen el idioma del sistema del móvil
        DatePicker(
            state = estado,
            title = { CabeceraCalendario("Elige una fecha", inicioTexto = 24.dp, estilo = Estilo.TITULO) },
            headline = {
                CabeceraCalendario(
                    estado.selectedDateMillis?.aLocalDateUtc()?.format(formatoFecha) ?: "Ninguna fecha",
                    inicioTexto = 24.dp,
                    estilo = Estilo.CABECERA
                )
            },
            showModeToggle = false // el modo "escribir la fecha" también sale en el idioma del sistema
        )
    }
}

/** Calendario de rango: se toca el día de inicio y el de fin. Con solo el inicio, añade ese día. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorRango(onElegir: (LocalDate, LocalDate) -> Unit, onCerrar: () -> Unit) {
    val estado = rememberDateRangePickerState()
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(
                onClick = {
                    val inicio = estado.selectedStartDateMillis?.aLocalDateUtc()
                    val fin = estado.selectedEndDateMillis?.aLocalDateUtc() ?: inicio
                    if (inicio != null && fin != null) onElegir(inicio, fin)
                },
                enabled = estado.selectedStartDateMillis != null
            ) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    ) {
        val inicio = estado.selectedStartDateMillis?.aLocalDateUtc()
        val fin = estado.selectedEndDateMillis?.aLocalDateUtc()
        DateRangePicker(
            state = estado,
            modifier = Modifier.weight(1f),
            title = { CabeceraCalendario("Elige los días", inicioTexto = 64.dp, estilo = Estilo.TITULO) },
            headline = {
                CabeceraCalendario(
                    when {
                        inicio == null -> "Toca el primer día"
                        fin == null -> "${inicio.format(formatoFecha)} – toca el último"
                        else -> textoRango(inicio, fin)
                    },
                    inicioTexto = 64.dp,
                    estilo = Estilo.CABECERA
                )
            },
            showModeToggle = false
        )
    }
}

private enum class Estilo { TITULO, CABECERA }

/**
 * Título o cabecera de un calendario, con los márgenes que usa Material por defecto
 * ([inicioTexto]: 24.dp en el calendario normal, 64.dp en el de rango).
 */
@Composable
private fun CabeceraCalendario(texto: String, inicioTexto: Dp, estilo: Estilo) {
    when (estilo) {
        Estilo.TITULO -> Text(
            texto,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = inicioTexto, end = 12.dp, top = 16.dp)
        )
        Estilo.CABECERA -> Text(
            texto,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = inicioTexto, end = 12.dp, bottom = 12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EventFormScreenPreview() {
    FamilyEventsTheme {
        EventFormScreen(
            eventoInicial = null,
            diasIniciales = listOf(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25)),
            onGuardar = { _, _, _ -> },
            onCancelar = {}
        )
    }
}
