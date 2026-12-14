package com.dutrilla.familyevents.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.rememberNavController

// Rutas de la app
private const val RUTA_LOGIN = "login"
private const val RUTA_LISTA = "lista"
private const val RUTA_EVENTO = "evento"
private const val ARG_ID = "id"

@Composable
fun FamilyEventsNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val viewModel: EventosViewModel = viewModel()
    val authViewModel: AuthViewModel = viewModel()

    // Si Firebase recuerda la sesión, se entra directo a la lista
    val inicio = remember { if (authViewModel.haySesion()) RUTA_LISTA else RUTA_LOGIN }

    NavHost(navController, startDestination = inicio, modifier = modifier) {
        composable(RUTA_LOGIN) {
            val estado by authViewModel.estado.collectAsState()

            // Cuando Firebase confirma el login, se navega a la lista
            LaunchedEffect(estado.logueado) {
                if (estado.logueado) {
                    navController.navigate(RUTA_LISTA) {
                        // Quita el login de la pila: Atrás en la lista sale de la app
                        popUpTo(RUTA_LOGIN) { inclusive = true }
                    }
                }
            }

            LoginScreen(
                onLogin = { email, password -> authViewModel.entrar(email, password) },
                cargando = estado.cargando,
                errorLogin = estado.error
            )
        }
        composable(RUTA_LISTA) {
            val eventos by viewModel.eventos.collectAsState()
            val error by viewModel.error.collectAsState()
            EventListScreen(
                eventos = eventos,
                error = error,
                onNuevo = { navController.navigate(RUTA_EVENTO) },
                onEventoClick = { id -> navController.navigate("$RUTA_EVENTO?$ARG_ID=$id") },
                onSalir = {
                    authViewModel.salir()
                    navController.navigate(RUTA_LOGIN) {
                        popUpTo(RUTA_LISTA) { inclusive = true }
                    }
                }
            )
        }
        // "evento" crea uno nuevo; "evento?id=abc123" edita ese evento
        composable(
            route = "$RUTA_EVENTO?$ARG_ID={$ARG_ID}",
            arguments = listOf(navArgument(ARG_ID) {
                type = NavType.StringType
                nullable = true // sin id: evento nuevo
                defaultValue = null
            })
        ) { entrada ->
            val id = entrada.arguments?.getString(ARG_ID)
            val evento = id?.let { viewModel.buscar(it) } // null si es nuevo

            EventFormScreen(
                eventoInicial = evento,
                onGuardar = { titulo, fecha, descripcion ->
                    if (evento == null) {
                        viewModel.crear(titulo, fecha, descripcion)
                    } else {
                        viewModel.actualizar(
                            evento.copy(titulo = titulo, fecha = fecha, descripcion = descripcion)
                        )
                    }
                    navController.popBackStack() // vuelve a la lista
                },
                onCancelar = { navController.popBackStack() }
            )
        }
    }
}
