package com.dutrilla.familyevents.ui

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dutrilla.familyevents.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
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
 * Sesión del usuario con Firebase Authentication: email y contraseña, o cuenta de Google.
 * Firebase recuerda la sesión en el móvil: si ya se entró, [haySesion] es true al abrir la app.
 */
class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _estado = MutableStateFlow(EstadoLogin())
    val estado: StateFlow<EstadoLogin> = _estado.asStateFlow()

    fun haySesion(): Boolean = auth.currentUser != null

    /** Email del usuario con sesión, en minúsculas (como los ids de "miembros"). */
    fun emailActual(): String? = auth.currentUser?.email?.lowercase()

    fun entrar(email: String, password: String) = intentarEntrar {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    /**
     * Entrar con Google mediante Credential Manager.
     * [context] tiene que ser la Activity (LocalContext.current): Android muestra encima la hoja de cuentas.
     * No se guarda en el ViewModel, solo se usa durante la llamada.
     */
    fun entrarConGoogle(context: Context) = intentarEntrar {
        // 1. Pedir a Android una cuenta de Google. default_web_client_id lo genera
        //    el plugin google-services a partir de google-services.json (cliente tipo 3)
        val opcion = GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()
        val peticion = GetCredentialRequest.Builder().addCredentialOption(opcion).build()
        val credencial = CredentialManager.create(context).getCredential(context, peticion).credential

        // 2. Sacar el "ID token" (la prueba firmada por Google de quién eres)
        if (credencial !is CustomCredential ||
            credencial.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) error("Credencial inesperada: ${credencial.type}")
        val idToken = GoogleIdTokenCredential.createFrom(credencial.data).idToken

        // 3. Dárselo a Firebase, que crea o recupera el usuario con ese email
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    /** Cierra la sesión de Firebase y olvida la cuenta de Google elegida (para poder elegir otra). */
    fun salir(context: Context) {
        auth.signOut()
        _estado.value = EstadoLogin()
        val appContext = context.applicationContext // sobrevive aunque se cierre la pantalla
        viewModelScope.launch {
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // No es grave: la sesión de Firebase ya está cerrada
            }
        }
    }

    /** Lógica común a las dos formas de entrar: ruedita, éxito o mensaje de error. */
    private fun intentarEntrar(login: suspend () -> Unit) {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                login()
                _estado.update { it.copy(cargando = false, logueado = true) }
            } catch (e: CancellationException) {
                throw e // la corrutina se canceló: no es un error de login
            } catch (e: GetCredentialCancellationException) {
                _estado.update { it.copy(cargando = false) } // cerró la hoja de cuentas: sin error
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = mensajeDeError(e)) }
            }
        }
    }

    private fun mensajeDeError(e: Exception): String = when (e) {
        is NoCredentialException -> "No hay cuentas de Google en este dispositivo"
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> "Email o contraseña incorrectos"
        is FirebaseNetworkException -> "Sin conexión a internet"
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Prueba más tarde"
        else -> "No se pudo entrar. Inténtalo de nuevo"
    }
}
