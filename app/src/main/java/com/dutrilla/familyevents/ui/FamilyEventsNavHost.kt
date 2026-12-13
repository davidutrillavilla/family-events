package com.dutrilla.familyevents.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
private const val SIN_ID = -1 // en la ruta del formulario: evento nuevo

@Composable
fun FamilyEventsNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val viewModel: EventosViewModel = viewModel()

    NavHost(navController, startDestination = RUTA_LOGIN, modifier = modifier) {
        composable(RUTA_LOGIN) {
            // Validación de prueba: hasta la etapa 4 (Firebase) entra cualquiera
            LoginScreen(onLogin = { _, _ ->
                navController.navigate(RUTA_LISTA) {
                    // Quita el login de la pila: Atrás en la lista sale de la app
                    popUpTo(RUTA_LOGIN) { inclusive = true }
                }
            })
        }
        composable(RUTA_LISTA) {
            val eventos by viewModel.eventos.collectAsState()
            EventListScreen(
                eventos = eventos,
                onNuevo = { navController.navigate(RUTA_EVENTO) },
                onEventoClick = { id -> navController.navigate("$RUTA_EVENTO?$ARG_ID=$id") }
            )
        }
        // "evento" crea uno nuevo; "evento?id=3" edita el evento 3
        composable(
            route = "$RUTA_EVENTO?$ARG_ID={$ARG_ID}",
            arguments = listOf(navArgument(ARG_ID) {
                type = NavType.IntType
                defaultValue = SIN_ID
            })
        ) { entrada ->
            val id = entrada.arguments?.getInt(ARG_ID) ?: SIN_ID
            val evento = viewModel.buscar(id) // null si es nuevo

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
