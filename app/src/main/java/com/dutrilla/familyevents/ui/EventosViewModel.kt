package com.dutrilla.familyevents.ui

import androidx.lifecycle.ViewModel
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.eventosDePrueba
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/**
 * Guarda los eventos y los modifica. Sobrevive al girar el móvil.
 * La lista siempre está ordenada por fecha, del más próximo al más lejano.
 * De momento los eventos viven en memoria; en la etapa 4 vendrán de Firestore.
 */
class EventosViewModel : ViewModel() {

    private val _eventos = MutableStateFlow(eventosDePrueba.ordenados())
    val eventos: StateFlow<List<Evento>> = _eventos.asStateFlow()

    // Provisional: en la etapa 4 los ids los generará Firestore
    private var siguienteId = (eventosDePrueba.maxOfOrNull { it.id } ?: 0) + 1

    fun buscar(id: Int): Evento? = _eventos.value.find { it.id == id }

    fun crear(titulo: String, fecha: LocalDate, descripcion: String?) {
        val nuevo = Evento(siguienteId++, titulo, fecha, descripcion)
        _eventos.update { lista -> (lista + nuevo).ordenados() }
    }

    fun actualizar(evento: Evento) {
        _eventos.update { lista ->
            lista.map { if (it.id == evento.id) evento else it }.ordenados()
        }
    }
}

private fun List<Evento>.ordenados(): List<Evento> = sortedBy { it.fecha }
