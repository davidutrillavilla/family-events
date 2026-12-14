package com.dutrilla.familyevents.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.R
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.eventosDePrueba
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate
import java.time.LocalTime

/** Cuánto se mete la tarjeta destacada dentro de la cabecera de color. */
internal val SOLAPE = 56.dp

/**
 * Pantalla principal: cabecera con saludo, el próximo evento destacado con cuenta atrás,
 * el resto de próximos y los ya celebrados (atenuados).
 * [hoy] y [hora] son parámetros para poder fijarlos en la vista previa.
 */
@Composable
fun EventListScreen(
    eventos: List<Evento>,
    onNuevo: () -> Unit,
    onEventoClick: (id: String) -> Unit,
    onSalir: () -> Unit,
    modifier: Modifier = Modifier,
    nombreUsuario: String? = null,
    error: String? = null,
    hoy: LocalDate = LocalDate.now(),
    hora: Int = LocalTime.now().hour
) {
    val grupos = remember(eventos, hoy) { agruparEventos(eventos, hoy) }
    val estadoLista = rememberLazyListState()
    // El botón se encoge a solo "+" al bajar por la lista, para no tapar las tarjetas
    val botonExpandido by remember { derivedStateOf { estadoLista.firstVisibleItemIndex == 0 } }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = estadoLista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "cabecera") {
                Column {
                    Cabecera(
                        nombreUsuario = nombreUsuario,
                        saludo = saludo(hora),
                        resumen = resumenCabecera(grupos),
                        onSalir = onSalir
                    )
                    // La tarjeta destacada sube y se monta sobre la cabecera de color
                    Box(Modifier.solapar(SOLAPE).padding(horizontal = 16.dp)) {
                        when {
                            grupos.destacado != null -> TarjetaDestacada(
                                grupos.destacado, hoy, onClick = { onEventoClick(grupos.destacado.id) }
                            )
                            eventos.isEmpty() -> EstadoVacio(onNuevo)
                            else -> TarjetaSinPlanes(onNuevo)
                        }
                    }
                }
            }
            error?.let {
                item(key = "error") { AvisoError(it, Modifier.padding(horizontal = 16.dp)) }
            }
            if (grupos.proximos.isNotEmpty()) {
                item(key = "titulo-proximos") { TituloSeccion("Próximos") }
                items(grupos.proximos, key = { it.id }) { evento ->
                    TarjetaEvento(
                        evento, hoy,
                        onClick = { onEventoClick(evento.id) },
                        modifier = Modifier.padding(horizontal = 16.dp).animateItem()
                    )
                }
            }
            if (grupos.pasados.isNotEmpty()) {
                item(key = "titulo-pasados") { TituloSeccion("Ya celebrados") }
                items(grupos.pasados, key = { it.id }) { evento ->
                    TarjetaEvento(
                        evento, hoy,
                        onClick = { onEventoClick(evento.id) },
                        modifier = Modifier.padding(horizontal = 16.dp).alpha(0.6f).animateItem()
                    )
                }
            }
        }

        if (eventos.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onNuevo,
                expanded = botonExpandido,
                icon = { Icon(painterResource(R.drawable.ic_anadir), contentDescription = null) },
                text = { Text("Nuevo evento") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
            )
        }
    }
}

private fun resumenCabecera(g: EventosAgrupados): String {
    val porDelante = (if (g.destacado != null) 1 else 0) + g.proximos.size
    return when (porDelante) {
        0 -> "No hay planes a la vista"
        1 -> "Tenéis un evento por delante"
        else -> "Tenéis $porDelante eventos por delante"
    }
}

// ---------------------------------------------------------------- Cabecera

@Composable
private fun Cabecera(nombreUsuario: String?, saludo: String, resumen: String, onSalir: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    val texto = colores.onPrimary
    Box(
        Modifier
            .fillMaxWidth()
            .fondoFestivo(colores) // degradado con "confeti" (Componentes.kt)
            .padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = SOLAPE + 24.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "FAMILY EVENTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = texto.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f)
                )
                MenuUsuario(nombreUsuario, texto, onSalir)
            }
            Spacer(Modifier.height(20.dp))
            Text("$saludo,", style = MaterialTheme.typography.titleMedium, color = texto.copy(alpha = 0.9f))
            Text(
                nombreUsuario ?: "familia",
                style = MaterialTheme.typography.headlineMedium,
                color = texto
            )
            Spacer(Modifier.height(4.dp))
            Text(resumen, style = MaterialTheme.typography.bodyMedium, color = texto.copy(alpha = 0.85f))
        }
    }
}

/** Círculo con la inicial del usuario; al tocarlo, menú con "Cerrar sesión". */
@Composable
private fun MenuUsuario(nombreUsuario: String?, colorTexto: Color, onSalir: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(colorTexto.copy(alpha = 0.22f))
                .border(1.5.dp, colorTexto.copy(alpha = 0.5f), CircleShape)
                .clickable { abierto = true },
            contentAlignment = Alignment.Center
        ) {
            Text(
                nombreUsuario?.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = colorTexto
            )
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Cerrar sesión") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null) },
                onClick = { abierto = false; onSalir() }
            )
        }
    }
}

// ---------------------------------------------------------------- Tarjetas

@Composable
private fun TarjetaDestacada(evento: Evento, hoy: LocalDate, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    ElevatedCard(
        onClick = onClick,
        colors = CardDefaults.elevatedCardColors(containerColor = colores.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            if (evento.momento(hoy) is Momento.EnCurso) {
                Etiqueta("EN CURSO", fondo = colores.tertiaryContainer, colorTexto = colores.onTertiaryContainer)
            } else {
                Etiqueta("PRÓXIMO", fondo = colores.primaryContainer, colorTexto = colores.onPrimaryContainer)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InsigniaFecha(evento.primerDia(), ancho = 68.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        evento.titulo,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        resumenDias(evento),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            // Cuenta atrás en grande
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colores.secondaryContainer)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_reloj),
                    contentDescription = null,
                    tint = colores.onSecondaryContainer
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    evento.momento(hoy).texto(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colores.onSecondaryContainer
                )
            }
            evento.descripcion?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TarjetaEvento(evento: Evento, hoy: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    val momento = evento.momento(hoy)
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = colores.surfaceContainerLow),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            InsigniaFecha(evento.primerDia(), ancho = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    evento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    textoDias(evento.diasDelEvento()),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (momento != Momento.Pasado) {
                        Etiqueta(momento.texto(), fondo = colores.primaryContainer, colorTexto = colores.onPrimaryContainer)
                    }
                    val n = evento.diasDelEvento().size
                    if (n > 1) {
                        Etiqueta("$n días", fondo = colores.tertiaryContainer, colorTexto = colores.onTertiaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        texto.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, top = 12.dp)
    )
}

// ---------------------------------------------------------------- Estados especiales

@Composable
private fun EstadoVacio(onNuevo: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = colores.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(96.dp).clip(CircleShape).background(colores.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_calendario),
                    contentDescription = null,
                    tint = colores.onPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("Aún no hay planes", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "Crea el primer evento y organizad entre todos el vermú, la comida y la cena.",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onNuevo) {
                Icon(painterResource(R.drawable.ic_anadir), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Crear evento")
            }
        }
    }
}

@Composable
private fun TarjetaSinPlanes(onNuevo: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    ElevatedCard(
        onClick = onNuevo,
        colors = CardDefaults.elevatedCardColors(containerColor = colores.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(colores.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_anadir), contentDescription = null, tint = colores.onPrimaryContainer)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Nada a la vista", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Toca para planear el próximo encuentro",
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AvisoError(texto: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}

/**
 * "4 y 27 – 30 de diciembre de 2026 · 5 días".
 * Los eventos antiguos no tienen la lista de días: se muestra su rango.
 */
fun resumenDias(evento: Evento): String {
    if (evento.dias.isEmpty()) return textoRango(evento.fechaInicio, evento.fechaFin)
    val texto = textoDias(evento.dias)
    return if (evento.dias.size > 1) "$texto · ${evento.dias.size} días" else texto
}

// ---------------------------------------------------------------- Vistas previas

@Preview(showBackground = true, heightDp = 900)
@Composable
fun EventListScreenPreview() {
    FamilyEventsTheme {
        EventListScreen(
            eventosDePrueba, onNuevo = {}, onEventoClick = {}, onSalir = {},
            nombreUsuario = "David", hoy = LocalDate.of(2026, 12, 14), hora = 10
        )
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
fun EventListScreenVaciaPreview() {
    FamilyEventsTheme {
        EventListScreen(emptyList(), onNuevo = {}, onEventoClick = {}, onSalir = {}, nombreUsuario = "Laura", hora = 21)
    }
}
