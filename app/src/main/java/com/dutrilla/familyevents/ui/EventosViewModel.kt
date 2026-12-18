package com.dutrilla.familyevents.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dutrilla.familyevents.data.EventosRepository
import com.dutrilla.familyevents.data.MiembrosRepository
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Servicio
import com.dutrilla.familyevents.model.TipoServicio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
    private val repositorio: EventosRepository = EventosRepository(),
    private val repositorioMiembros: MiembrosRepository = MiembrosRepository()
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

    /** Miembros de la familia (email → nombre), para mostrar y elegir encargados. */
    val miembros: StateFlow<Map<String, String>> = repositorio.observarUsuario()
        .flatMapLatest { usuario ->
            if (usuario == null) flowOf(emptyMap())
            else repositorioMiembros.observarMiembros().catch { emit(emptyMap()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun buscar(id: String): Evento? = eventos.value.find { it.id == id }

    /**
     * Fichas (días) de un evento, en tiempo real.
     * Si Firestore da error (p. ej. sin permiso), avisa y devuelve lista vacía en vez de cerrar la app.
     */
    fun fichas(idEvento: String): Flow<List<FichaFecha>> = repositorio.observarFichas(idEvento)
        .catch {
            _error.value = "No se pudieron cargar los días del evento"
            emit(emptyList())
        }

    fun crear(titulo: String, descripcion: String?, fechas: List<LocalDate>) =
        guardar { repositorio.crearEvento(titulo, descripcion, fechas) }

    fun actualizar(idEvento: String, titulo: String, descripcion: String?, fechas: List<LocalDate>) =
        guardar { repositorio.actualizarEvento(idEvento, titulo, descripcion, fechas) }

    /** Borra el evento y todos sus días. */
    fun borrar(idEvento: String) =
        guardar(mensajeError = "No se pudo borrar el evento") { repositorio.borrarEvento(idEvento) }

    /** Guarda en una ficha solo los servicios que han cambiado (cada uno por separado). */
    fun guardarServicios(idEvento: String, fecha: LocalDate, cambios: Map<TipoServicio, Servicio>) =
        guardar {
            cambios.forEach { (tipo, servicio) ->
                repositorio.guardarServicio(idEvento, fecha, tipo, servicio)
            }
        }

    /** Ejecuta una escritura en segundo plano y muestra un aviso si falla. */
    private fun guardar(
        mensajeError: String = "No se pudo guardar el evento",
        operacion: suspend () -> Unit
    ) {
        viewModelScope.launch {
            try {
                operacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = mensajeError
            }
        }
    }
}
