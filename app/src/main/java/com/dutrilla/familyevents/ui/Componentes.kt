package com.dutrilla.familyevents.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.R
import com.dutrilla.familyevents.model.TipoServicio
import java.time.LocalDate
import kotlin.math.abs

// Piezas visuales que comparten varias pantallas: la "marca" de la app.

/**
 * Fondo de cabecera: degradado terracota → mostaza con círculos translúcidos (confeti).
 * Se usa en la lista y en el detalle para que la app se reconozca.
 */
fun Modifier.fondoFestivo(colores: ColorScheme, esquinas: Dp = 36.dp): Modifier = this
    .clip(RoundedCornerShape(bottomStart = esquinas, bottomEnd = esquinas))
    .background(Brush.linearGradient(listOf(colores.primary, colores.secondary)))
    .drawBehind {
        val c = colores.onPrimary
        drawCircle(c.copy(alpha = 0.10f), radius = size.width * 0.42f, center = Offset(size.width * 0.95f, 0f))
        drawCircle(c.copy(alpha = 0.07f), radius = size.width * 0.22f, center = Offset(size.width * 0.70f, size.height * 0.95f))
        drawCircle(c.copy(alpha = 0.12f), radius = 10.dp.toPx(), center = Offset(size.width * 0.12f, size.height * 0.78f))
        drawCircle(c.copy(alpha = 0.16f), radius = 5.dp.toPx(), center = Offset(size.width * 0.52f, size.height * 0.18f))
    }

/**
 * Sube el contenido [cantidad] hacia arriba sin dejar hueco debajo.
 * Es un layout propio: se mide normal y se coloca más arriba, declarando menos alto.
 */
fun Modifier.solapar(cantidad: Dp) = layout { medible, restricciones ->
    val colocable = medible.measure(restricciones)
    val px = cantidad.roundToPx()
    layout(colocable.width, (colocable.height - px).coerceAtLeast(0)) {
        colocable.place(0, -px)
    }
}

/** Hoja de calendario: franja con el mes, el día en grande y el día de la semana. */
@Composable
fun InsigniaFecha(fecha: LocalDate, ancho: Dp, resaltada: Boolean = false) {
    val colores = MaterialTheme.colorScheme
    val grande = ancho >= 64.dp
    Column(
        Modifier
            .width(ancho)
            .clip(RoundedCornerShape(14.dp))
            .background(colores.surfaceContainerLowest)
            .border(
                if (resaltada) 2.dp else 1.dp,
                if (resaltada) colores.primary else colores.outlineVariant,
                RoundedCornerShape(14.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            fecha.mesCorto(),
            style = MaterialTheme.typography.labelSmall,
            color = colores.onPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(colores.primary)
                .padding(vertical = 3.dp)
        )
        Text(
            fecha.dayOfMonth.toString(),
            style = if (grande) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
            color = colores.onSurface
        )
        Text(
            fecha.diaSemanaCorto(),
            style = MaterialTheme.typography.labelSmall,
            color = colores.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

/** Pastilla pequeña de color: "En 5 días", "6 días", "PRÓXIMO". */
@Composable
fun Etiqueta(texto: String, fondo: Color, colorTexto: Color, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = colorTexto,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * Círculo con la inicial de un miembro. Cada persona tiene siempre el mismo color
 * (se elige a partir de su email), así se la reconoce de un vistazo.
 */
@Composable
fun Avatar(nombre: String, clave: String, tamano: Dp = 32.dp, estilo: TextStyle = MaterialTheme.typography.labelLarge) {
    val (fondo, texto) = coloresPersona(clave)
    Box(
        Modifier.size(tamano).clip(CircleShape).background(fondo),
        contentAlignment = Alignment.Center
    ) {
        Text(nombre.firstOrNull()?.uppercase() ?: "?", style = estilo, color = texto)
    }
}

/** Par (fondo, texto) para una persona, estable entre sesiones. */
@Composable
fun coloresPersona(clave: String): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    val opciones = listOf(
        c.primaryContainer to c.onPrimaryContainer,
        c.secondaryContainer to c.onSecondaryContainer,
        c.tertiaryContainer to c.onTertiaryContainer
    )
    // hashCode de String es el mismo en todas las ejecuciones (igual que en Java)
    return opciones[abs(clave.lowercase().hashCode()) % opciones.size]
}

/** Icono de cada servicio. */
@DrawableRes
fun TipoServicio.icono(): Int = when (this) {
    TipoServicio.VERMU -> R.drawable.ic_vermu
    TipoServicio.COMIDA -> R.drawable.ic_comida
    TipoServicio.CENA -> R.drawable.ic_cena
    TipoServicio.OTROS -> R.drawable.ic_otros
}

/** Color de cada servicio (fondo, icono): vermú mostaza, comida terracota, cena oliva, otros oscuro. */
@Composable
fun TipoServicio.colores(): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (this) {
        TipoServicio.VERMU -> c.secondaryContainer to c.onSecondaryContainer
        TipoServicio.COMIDA -> c.primaryContainer to c.onPrimaryContainer
        TipoServicio.CENA -> c.tertiaryContainer to c.onTertiaryContainer
        // Otros: oscuro, para distinguirlo de los tres de comer y del gris de "sin organizar"
        TipoServicio.OTROS -> c.inverseSurface to c.inverseOnSurface
    }
}

/** Círculo de color con el icono del servicio. */
@Composable
fun IconoServicio(tipo: TipoServicio, tamano: Dp = 40.dp, apagado: Boolean = false) {
    val (fondo, tinta) = tipo.colores()
    val c = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(if (apagado) c.surfaceContainerHigh else fondo),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(tipo.icono()),
            contentDescription = tipo.nombre,
            tint = if (apagado) c.onSurfaceVariant.copy(alpha = 0.6f) else tinta,
            modifier = Modifier.size(tamano * 0.5f)
        )
    }
}
