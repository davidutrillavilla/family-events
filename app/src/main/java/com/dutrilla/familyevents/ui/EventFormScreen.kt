package com.dutrilla.familyevents.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate

/**
 * Formulario de un evento. Con [eventoInicial] = null crea uno nuevo;
 * con un evento, lo edita (paso 3e).
 * No sabe nada del ViewModel ni de la navegación: solo avisa con onGuardar / onCancelar.
 */
@Composable
fun EventFormScreen(
    eventoInicial: Evento?,
    onGuardar: (titulo: String, fecha: LocalDate, descripcion: String?) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    // rememberSaveable: lo escrito no se pierde al girar el móvil
    var titulo by rememberSaveable { mutableStateOf(eventoInicial?.titulo ?: "") }
    var fecha by rememberSaveable { mutableStateOf(eventoInicial?.fecha) }
    var descripcion by rememberSaveable { mutableStateOf(eventoInicial?.descripcion ?: "") }

    var tituloError by rememberSaveable { mutableStateOf<String?>(null) }
    var fechaError by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            if (eventoInicial == null) "Nuevo evento" else "Editar evento",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(24.dp))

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

        OutlinedButton(
            onClick = { mostrarCalendario = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(fecha?.let { "Fecha: ${it.format(formatoFecha)}" } ?: "Elegir fecha")
        }
        fechaError?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción (opcional)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
        ) {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
            Button(onClick = {
                val tituloLimpio = titulo.trim()
                tituloError = if (tituloLimpio.isEmpty()) "El título es obligatorio" else null
                fechaError = if (fecha == null) "La fecha es obligatoria" else null
                val fechaElegida = fecha
                if (tituloError == null && fechaElegida != null) {
                    onGuardar(tituloLimpio, fechaElegida, descripcion.trim().ifEmpty { null })
                }
            }) {
                Text("Guardar")
            }
        }
    }

    if (mostrarCalendario) {
        SelectorFecha(
            fechaInicial = fecha,
            onElegir = { fecha = it; fechaError = null; mostrarCalendario = false },
            onCerrar = { mostrarCalendario = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorFecha(
    fechaInicial: LocalDate?,
    onElegir: (LocalDate) -> Unit,
    onCerrar: () -> Unit
) {
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = (fechaInicial ?: LocalDate.now()).aMillisUtc()
    )
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { onElegir(it.aLocalDateUtc()) }
            }) { Text("Aceptar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    ) {
        DatePicker(state = estado)
    }
}

@Preview(showBackground = true)
@Composable
fun EventFormScreenPreview() {
    FamilyEventsTheme {
        EventFormScreen(eventoInicial = null, onGuardar = { _, _, _ -> }, onCancelar = {})
    }
}
