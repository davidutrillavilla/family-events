package com.dutrilla.familyevents.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dutrilla.familyevents.data.EventosRepository
import com.dutrilla.familyevents.model.Evento
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Eventos compartidos en Firestore, en tiempo real y ordenados por fecha.
 * Sobrevive al girar el móvil.
 */
@OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
class EventosViewModel(
    private val repositorio: EventosRepository = EventosRepository()
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /**
     * Con sesión: escucha los eventos de Firestore. Sin sesión: lista vacía.
     * Al cerrar sesión deja de escuchar, y al volver a entrar empieza de nuevo.
     */
    val eventos: StateFlow<List<Evento>> = repositorio.observarUsuario()
        .flatMapLatest { usuario ->
            if (usuario == null) {
                flowOf(emptyList())
            } else {
                repositorio.observarEventos()
                    .onEach { _error.value = null }
                    .catch {
                        _error.value = "No se pudieron cargar los eventos"
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun buscar(id: String): Evento? = eventos.value.find { it.id == id }

    fun crear(titulo: String, fecha: LocalDate, descripcion: String?) =
        guardar { repositorio.crear(titulo, fecha, descripcion) }

    fun actualizar(evento: Evento) =
        guardar { repositorio.actualizar(evento) }

    /** Ejecuta una escritura en segundo plano y muestra un aviso si falla. */
    private fun guardar(operacion: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo guardar el evento"
            }
        }
    }
}
