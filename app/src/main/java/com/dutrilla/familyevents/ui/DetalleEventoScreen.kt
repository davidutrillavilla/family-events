package com.dutrilla.familyevents.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.R
import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Gasto
import com.dutrilla.familyevents.model.Servicio
import com.dutrilla.familyevents.model.TipoServicio
import com.dutrilla.familyevents.model.eventosDePrueba
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme
import java.time.LocalDate

/**
 * Detalle de un evento: cabecera de color con cifras, las cuentas y una tarjeta por día.
 * [fichas] es null mientras llegan de Firestore.
 * [nombres] traduce el email del encargado a su nombre (colección "miembros").
 */
@Composable
fun DetalleEventoScreen(
    evento: Evento,
    fichas: List<FichaFecha>?,
    nombres: Map<String, String>,
    onEditar: () -> Unit,
    onFichaClick: (fecha: LocalDate) -> Unit,
    onVolver: () -> Unit,
    onBorrar: () -> Unit,
    modifier: Modifier = Modifier,
    hoy: LocalDate = LocalDate.now()
) {
    // Cálculo rápido (pocos datos): se rehace en cada repintado, sin remember
    val cuentas = fichas?.let { calcularCuentas(it, nombres) }
    // rememberSaveable: si giras el móvil con el diálogo abierto, sigue abierto
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }

    if (confirmarBorrado) {
        DialogoBorrar(
            evento = evento,
            onConfirmar = {
                confirmarBorrado = false
                onBorrar()
            },
            onCancelar = { confirmarBorrado = false }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cabecera") {
            Column {
                Cabecera(evento, hoy, onVolver, onEditar, onBorrar = { confirmarBorrado = true })
                Box(Modifier.solapar(SOLAPE).padding(horizontal = 16.dp)) {
                    TarjetaCifras(evento, fichas, cuentas)
                }
            }
        }
        if (cuentas != null) {
            item(key = "cuentas") {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Titulo("Cuentas")
                    TarjetaCuentas(cuentas, nombres)
                }
            }
        }
        item(key = "titulo-dias") { Titulo("Días", Modifier.padding(horizontal = 16.dp)) }
        when {
            fichas == null -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            fichas.isEmpty() -> item {
                Text("Este evento no tiene días", Modifier.padding(horizontal = 24.dp))
            }
            else -> items(fichas, key = { it.fecha.toString() }) { ficha ->
                TarjetaDia(
                    ficha, nombres,
                    esHoy = ficha.fecha == hoy,
                    onClick = { onFichaClick(ficha.fecha) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Borrar

/** Pide confirmación antes de borrar: explica qué se pierde y que no se puede deshacer. */
@Composable
private fun DialogoBorrar(evento: Evento, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    val dias = evento.diasDelEvento().size
    val queSeBorra = if (dias == 1) "su día" else "sus $dias días"
    AlertDialog(
        onDismissRequest = onCancelar,
        icon = { Icon(painterResource(R.drawable.ic_papelera), contentDescription = null) },
        title = { Text("¿Borrar «${evento.titulo}»?") },
        text = {
            Text("Se borrarán también $queSeBorra con todo lo organizado y las cuentas. No se puede deshacer.")
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) { Text("Borrar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

// ---------------------------------------------------------------- Cabecera y cifras

@Composable
private fun Cabecera(
    evento: Evento,
    hoy: LocalDate,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onBorrar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val texto = colores.onPrimary
    Column(
        Modifier
            .fillMaxWidth()
            .fondoFestivo(colores)
            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = SOLAPE + 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(painterResource(R.drawable.ic_flecha_volver), contentDescription = "Volver", tint = texto)
            }
            Spacer(Modifier.weight(1f))
            // Botón "Editar" translúcido sobre el degradado
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(texto.copy(alpha = 0.18f))
                    .clickable(onClick = onEditar)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(painterResource(R.drawable.ic_editar), contentDescription = null, tint = texto, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Editar", style = MaterialTheme.typography.labelLarge, color = texto)
            }
            Spacer(Modifier.width(8.dp))
            // Papelera: solo pide confirmación; el borrado real lo hace el diálogo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(texto.copy(alpha = 0.18f))
                    .clickable(onClick = onBorrar)
            ) {
                Icon(painterResource(R.drawable.ic_papelera), contentDescription = "Borrar evento", tint = texto, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.padding(start = 16.dp, top = 12.dp)) {
            val momento = evento.momento(hoy)
            Etiqueta(
                if (momento == Momento.Pasado) "Celebrado" else momento.texto(),
                fondo = texto.copy(alpha = 0.18f),
                colorTexto = texto
            )
            Spacer(Modifier.height(10.dp))
            Text(evento.titulo, style = MaterialTheme.typography.headlineMedium, color = texto)
            Text(textoDias(evento.diasDelEvento()), style = MaterialTheme.typography.bodyMedium, color = texto.copy(alpha = 0.88f))
            evento.descripcion?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = texto.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

/** Tres cifras de un vistazo: días, total y lo que toca a cada uno. */
@Composable
private fun TarjetaCifras(evento: Evento, fichas: List<FichaFecha>?, cuentas: Cuentas?) {
    val colores = MaterialTheme.colorScheme
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = colores.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(vertical = 18.dp).height(IntrinsicSize.Min)) {
            val total = fichas?.sumOf { it.totalCentimos() }
            Cifra("Días", evento.diasDelEvento().size.toString(), Modifier.weight(1f))
            VerticalDivider(color = colores.outlineVariant)
            Cifra("Total", total?.aTextoEuros() ?: "…", Modifier.weight(1f), destacada = true)
            VerticalDivider(color = colores.outlineVariant)
            val porPersona = cuentas?.saldos?.maxOfOrNull { it.corresponde }
            Cifra("Cada uno", porPersona?.aTextoEuros() ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Cifra(etiqueta: String, valor: String, modifier: Modifier, destacada: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            valor,
            style = MaterialTheme.typography.titleLarge,
            color = if (destacada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            etiqueta.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
    )
}

// ---------------------------------------------------------------- Cuentas

/** Reparto a partes iguales: lo que ha puesto cada uno, su saldo y quién paga a quién. */
@Composable
private fun TarjetaCuentas(cuentas: Cuentas, nombres: Map<String, String>) {
    val colores = MaterialTheme.colorScheme
    val nombre = { email: String -> nombres[email] ?: email }
    Card(
        colors = CardDefaults.cardColors(containerColor = colores.surfaceContainerLowest),
        border = BorderStroke(1.dp, colores.outlineVariant),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            cuentas.saldos.forEachIndexed { i, s ->
                if (i > 0) Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.nombre, s.email, tamano = 40.dp, estilo = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.nombre, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Ha puesto ${s.pagado.aTextoEuros()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant
                        )
                    }
                    PastillaSaldo(s.saldo)
                }
            }

            if (cuentas.transferencias.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    "PARA QUEDAR EN PAZ",
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.onSurfaceVariant
                )
                cuentas.transferencias.forEach { t ->
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colores.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Avatar(nombre(t.de), t.de, tamano = 28.dp)
                        Icon(
                            painterResource(R.drawable.ic_flecha_derecha),
                            contentDescription = "paga a",
                            tint = colores.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp).size(16.dp)
                        )
                        Avatar(nombre(t.para), t.para, tamano = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${nombre(t.de)} paga a ${nombre(t.para)}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(t.centimos.aTextoEuros(), style = MaterialTheme.typography.titleSmall, color = colores.primary)
                    }
                }
            } else if (cuentas.total > 0) {
                Spacer(Modifier.height(14.dp))
                Text("Estáis en paz: nadie debe nada 🎉", style = MaterialTheme.typography.bodyMedium)
            }

            if (cuentas.sinEncargado > 0) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = colores.errorContainer,
                    contentColor = colores.onErrorContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Hay ${cuentas.sinEncargado.aTextoEuros()} en gastos sin una persona de la familia: no se incluyen en las cuentas",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

/** "+60,20 €" en oliva (le deben), "−30,10 €" en rojo suave (debe), "En paz" en gris. */
@Composable
private fun PastillaSaldo(saldo: Long) {
    val c = MaterialTheme.colorScheme
    val (fondo, texto) = when {
        saldo > 0 -> c.tertiaryContainer to c.onTertiaryContainer
        saldo < 0 -> c.errorContainer to c.onErrorContainer
        else -> c.surfaceContainerHigh to c.onSurfaceVariant
    }
    Column(horizontalAlignment = Alignment.End) {
        Etiqueta(if (saldo == 0L) "En paz" else saldo.aTextoSaldo(), fondo, texto)
        if (saldo != 0L) {
            Text(
                if (saldo > 0) "le deben" else "debe",
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, end = 4.dp)
            )
        }
    }
}

// ---------------------------------------------------------------- Días

@Composable
private fun TarjetaDia(
    ficha: FichaFecha,
    nombres: Map<String, String>,
    esHoy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = MaterialTheme.colorScheme
    // El progreso solo cuenta los servicios obligatorios (vermú, comida y cena), no "Otros"
    val obligatorios = TipoServicio.entries.filterNot { it.opcional }
    val organizados = obligatorios.count { !ficha.servicio(it).estaVacio() }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = colores.surfaceContainerLow),
        border = if (esHoy) BorderStroke(2.dp, colores.primary) else null,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InsigniaFecha(ficha.fecha, ancho = 52.dp, resaltada = esHoy)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ficha.fecha.textoFicha(), style = MaterialTheme.typography.titleMedium)
                        if (esHoy) {
                            Spacer(Modifier.width(8.dp))
                            Etiqueta("HOY", colores.primary, colores.onPrimary)
                        }
                    }
                    Text(
                        "$organizados de ${obligatorios.size} organizados",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { organizados / obligatorios.size.toFloat() },
                        color = colores.primary,
                        trackColor = colores.surfaceContainerHighest,
                        drawStopIndicator = {},
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                    )
                }
                val total = ficha.totalCentimos()
                if (total > 0) {
                    Spacer(Modifier.width(12.dp))
                    Text(total.aTextoEuros(), style = MaterialTheme.typography.titleMedium)
                }
                Icon(
                    painterResource(R.drawable.ic_siguiente),
                    contentDescription = null,
                    tint = colores.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            TipoServicio.entries.forEach { tipo ->
                val servicio = ficha.servicio(tipo)
                // "Otros" vacío no se muestra: la tarjeta no se llena de "Sin organizar"
                if (!(tipo.opcional && servicio.estaVacio())) {
                    FilaServicio(tipo, servicio, nombres)
                }
            }
        }
    }
}

/** Icono del servicio, qué es (o "Sin organizar"), encargado y precio. */
@Composable
private fun FilaServicio(tipo: TipoServicio, servicio: Servicio, nombres: Map<String, String>) {
    val colores = MaterialTheme.colorScheme
    val vacio = servicio.estaVacio()
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconoServicio(tipo, tamano = 36.dp, apagado = vacio)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tipo.nombre, style = MaterialTheme.typography.labelMedium, color = colores.onSurfaceVariant)
            Text(
                servicio.descripcion.ifBlank { if (vacio) "Sin organizar" else "—" },
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = if (vacio) FontStyle.Italic else FontStyle.Normal,
                color = if (vacio) colores.onSurfaceVariant.copy(alpha = 0.7f) else colores.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Quién ha pagado: con una persona, su avatar y su nombre; con varias, sus avatares juntos
        val pagadores = servicio.gastos.mapNotNull { it.email?.lowercase() }.distinct()
        if (pagadores.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((-6).dp), // se solapan un poco
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(CircleShape)
                    .background(colores.surfaceContainerHighest)
                    .padding(start = 3.dp, end = if (pagadores.size == 1) 10.dp else 3.dp, top = 3.dp, bottom = 3.dp)
            ) {
                pagadores.forEach { email ->
                    Avatar(nombres[email] ?: email, email, tamano = 22.dp, estilo = MaterialTheme.typography.labelSmall)
                }
                if (pagadores.size == 1) {
                    val email = pagadores.single()
                    Text(
                        nombres[email] ?: email,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 12.dp) // compensa el solape
                    )
                }
            }
        }
        if (servicio.totalCentimos > 0) {
            Text(
                servicio.totalCentimos.aTextoEuros(),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}


@Preview(showBackground = true, heightDp = 1400)
@Composable
fun DetalleEventoScreenPreview() {
    val evento = eventosDePrueba[2]
    val fichas = listOf(
        FichaFecha(
            LocalDate.of(2026, 8, 3),
            vermu = Servicio("Bar Paco", listOf(Gasto("david@ejemplo.com", 3000))),
            cena = Servicio(
                "Pizzas en casa",
                listOf(Gasto("ana@ejemplo.com", 3500), Gasto("david@ejemplo.com", 1500))
            )
        ),
        FichaFecha(LocalDate.of(2026, 8, 4)),
        FichaFecha(LocalDate.of(2026, 8, 5), comida = Servicio("Paella", listOf(Gasto(null, 8550))))
    )
    FamilyEventsTheme {
        DetalleEventoScreen(
            evento = evento,
            fichas = fichas,
            nombres = mapOf("david@ejemplo.com" to "David", "ana@ejemplo.com" to "Ana", "laura@ejemplo.com" to "Laura"),
            onEditar = {},
            onBorrar = {},
            onFichaClick = {},
            onVolver = {},
            hoy = LocalDate.of(2026, 8, 4)
        )
    }
}
