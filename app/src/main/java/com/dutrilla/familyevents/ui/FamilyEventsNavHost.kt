package com.dutrilla.familyevents.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.rememberNavController
import java.time.LocalDate

// Rutas de la app
private const val RUTA_LOGIN = "login"
private const val RUTA_LISTA = "lista"
private const val RUTA_EVENTO = "evento"
private const val RUTA_DETALLE = "detalle"
private const val RUTA_FICHA = "ficha"
private const val ARG_ID = "id"
private const val ARG_FECHA = "fecha"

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

            // La Activity actual: Credential Manager la necesita para mostrar la hoja de cuentas
            val context = LocalContext.current
            LoginScreen(
                onLogin = { email, password -> authViewModel.entrar(email, password) },
                onLoginGoogle = { authViewModel.entrarConGoogle(context) },
                cargando = estado.cargando,
                errorLogin = estado.error
            )
        }
        composable(RUTA_LISTA) {
            val eventos by viewModel.eventos.collectAsState()
            val error by viewModel.error.collectAsState()
            val miembros by viewModel.miembros.collectAsState()
            val context = LocalContext.current
            EventListScreen(
                eventos = eventos,
                error = error,
                nombreUsuario = authViewModel.emailActual()?.let { miembros[it] },
                onNuevo = { navController.navigate(RUTA_EVENTO) },
                onEventoClick = { id -> navController.navigate("$RUTA_DETALLE/$id") },
                onSalir = {
                    authViewModel.salir(context)
                    navController.navigate(RUTA_LOGIN) {
                        popUpTo(RUTA_LISTA) { inclusive = true }
                    }
                }
            )
        }
        // "detalle/abc123": detalle del evento con sus fichas
        composable(
            route = "$RUTA_DETALLE/{$ARG_ID}",
            arguments = listOf(navArgument(ARG_ID) { type = NavType.StringType })
        ) { entrada ->
            val id = entrada.arguments?.getString(ARG_ID).orEmpty()
            // Se busca en la lista observada: si alguien lo edita, el detalle se actualiza solo
            val eventos by viewModel.eventos.collectAsState()
            val evento = eventos.find { it.id == id }
            val fichas by remember(id) { viewModel.fichas(id) }.collectAsState(initial = null)
            val nombres by viewModel.miembros.collectAsState()

            if (evento == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                // El detalle lleva su propia cabecera de color con la flecha de volver
                DetalleEventoScreen(
                    evento = evento,
                    fichas = fichas,
                    nombres = nombres,
                    onEditar = { navController.navigate("$RUTA_EVENTO?$ARG_ID=$id") },
                    onFichaClick = { fecha -> navController.navigate("$RUTA_FICHA/$id/$fecha") },
                    onVolver = { navController.popBackStack() },
                    // Primero se vuelve a la lista y luego se borra: así el detalle no se
                    // queda mostrando un evento que ya no existe
                    onBorrar = {
                        navController.popBackStack()
                        viewModel.borrar(id)
                    }
                )
            }
        }
        // "ficha/abc123/2026-12-13": ficha de un día del evento
        composable(
            route = "$RUTA_FICHA/{$ARG_ID}/{$ARG_FECHA}",
            arguments = listOf(
                navArgument(ARG_ID) { type = NavType.StringType },
                navArgument(ARG_FECHA) { type = NavType.StringType }
            )
        ) { entrada ->
            val id = entrada.arguments?.getString(ARG_ID).orEmpty()
            val fecha = LocalDate.parse(entrada.arguments?.getString(ARG_FECHA))
            val fichas by remember(id) { viewModel.fichas(id) }.collectAsState(initial = null)
            val miembros by viewModel.miembros.collectAsState()
            val ficha = fichas?.find { it.fecha == fecha }

            ConBarraVolver("Ficha del día", onVolver = { navController.popBackStack() }) { relleno ->
                when {
                    fichas == null -> Box(relleno.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    ficha == null -> Box(relleno.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Este día ya no está en el evento")
                    }
                    else -> FichaScreen(
                        ficha = ficha,
                        miembros = miembros,
                        yo = authViewModel.emailActual(),
                        onGuardar = { cambios ->
                            viewModel.guardarServicios(id, fecha, cambios)
                            navController.popBackStack() // vuelve al detalle
                        },
                        onCancelar = { navController.popBackStack() },
                        modifier = relleno
                    )
                }
            }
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

            // Días que ya tiene el evento: hay que leer sus fichas de Firestore.
            // null mientras llegan; un evento nuevo empieza sin días.
            val diasIniciales: List<LocalDate>? = if (evento == null) {
                emptyList()
            } else {
                val fichas by remember(evento.id) { viewModel.fichas(evento.id) }
                    .collectAsState(initial = null)
                fichas?.map { it.fecha }
            }

            val tituloBarra = if (id == null) "Nuevo evento" else "Editar evento"
            ConBarraVolver(tituloBarra, onVolver = { navController.popBackStack() }) { relleno ->
                if (diasIniciales == null) {
                    Box(relleno.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    EventFormScreen(
                        eventoInicial = evento,
                        diasIniciales = diasIniciales,
                        onGuardar = { titulo, descripcion, dias ->
                            if (evento == null) {
                                viewModel.crear(titulo, descripcion, dias)
                            } else {
                                viewModel.actualizar(evento.id, titulo, descripcion, dias)
                            }
                            navController.popBackStack() // vuelve a donde se estaba
                        },
                        onCancelar = { navController.popBackStack() },
                        modifier = relleno
                    )
                }
            }
        }
    }
}
