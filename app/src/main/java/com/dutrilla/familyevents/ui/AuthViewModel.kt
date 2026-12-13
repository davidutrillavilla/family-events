package com.dutrilla.familyevents.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Estado de la pantalla de login. */
data class EstadoLogin(
    val cargando: Boolean = false,
    val error: String? = null,
    val logueado: Boolean = false
)

/**
 * Sesión del usuario con Firebase Authentication (email y contraseña).
 * Firebase recuerda la sesión en el móvil: si ya se entró, [haySesion] es true al abrir la app.
 */
class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _estado = MutableStateFlow(EstadoLogin())
    val estado: StateFlow<EstadoLogin> = _estado.asStateFlow()

    fun haySesion(): Boolean = auth.currentUser != null

    fun entrar(email: String, password: String) {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                _estado.update { it.copy(cargando = false, logueado = true) }
            } catch (e: CancellationException) {
                throw e // la corrutina se canceló: no es un error de login
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = mensajeDeError(e)) }
            }
        }
    }

    fun salir() {
        auth.signOut()
        _estado.value = EstadoLogin()
    }

    private fun mensajeDeError(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> "Email o contraseña incorrectos"
        is FirebaseNetworkException -> "Sin conexión a internet"
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Prueba más tarde"
        else -> "No se pudo entrar. Inténtalo de nuevo"
    }
}
