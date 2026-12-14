package com.dutrilla.familyevents.ui

import com.dutrilla.familyevents.model.Evento
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** En qué momento está un evento respecto a hoy. */
sealed interface Momento {
    /** Aún no ha empezado: faltan [dias] días (1 = mañana). */
    data class Futuro(val dias: Long) : Momento

    /** Hoy está entre el primer y el último día. [diaActual] es null si hoy es un hueco entre días sueltos. */
    data class EnCurso(val diaActual: Int?, val totalDias: Int) : Momento

    /** Ya terminó. */
    data object Pasado : Momento
}

/** Todos los días del evento, ordenados. Los eventos antiguos sin lista usan su rango. */
fun Evento.diasDelEvento(): List<LocalDate> =
    if (dias.isNotEmpty()) dias.sorted()
    else generateSequence(fechaInicio) { it.plusDays(1) }.takeWhile { it <= fechaFin }.toList()

fun Evento.primerDia(): LocalDate = dias.minOrNull() ?: fechaInicio
fun Evento.ultimoDia(): LocalDate = dias.maxOrNull() ?: fechaFin

fun Evento.momento(hoy: LocalDate): Momento = when {
    hoy < primerDia() -> Momento.Futuro(ChronoUnit.DAYS.between(hoy, primerDia()))
    hoy > ultimoDia() -> Momento.Pasado
    else -> {
        val todos = diasDelEvento()
        val indice = todos.indexOf(hoy)
        Momento.EnCurso(if (indice >= 0) indice + 1 else null, todos.size)
    }
}

/** "Mañana", "En 5 días", "En 3 semanas", "Hoy · día 2 de 3"… */
fun Momento.texto(): String = when (this) {
    is Momento.Futuro -> when {
        dias == 1L -> "Mañana"
        dias < 14 -> "En $dias días"
        dias < 60 -> "En ${dias / 7} semanas"
        else -> "En ${dias / 30} meses"
    }
    is Momento.EnCurso -> when {
        diaActual == null -> "En curso"
        totalDias == 1 -> "¡Es hoy!"
        else -> "Hoy · día $diaActual de $totalDias"
    }
    Momento.Pasado -> "Celebrado"
}

/** Eventos de la pantalla principal: el próximo destacado, el resto de próximos y los ya celebrados. */
data class EventosAgrupados(
    val destacado: Evento?,
    val proximos: List<Evento>,
    val pasados: List<Evento>
)

/** Próximos (y en curso) del más cercano al más lejano; celebrados del más reciente al más antiguo. */
fun agruparEventos(eventos: List<Evento>, hoy: LocalDate): EventosAgrupados {
    val (pasados, porDelante) = eventos.partition { it.momento(hoy) == Momento.Pasado }
    val ordenados = porDelante.sortedBy { it.primerDia() }
    return EventosAgrupados(
        destacado = ordenados.firstOrNull(),
        proximos = ordenados.drop(1),
        pasados = pasados.sortedByDescending { it.ultimoDia() }
    )
}

/** Saludo según la hora: "Buenos días" (6–13 h), "Buenas tardes" (14–20 h), "Buenas noches". */
fun saludo(hora: Int): String = when (hora) {
    in 6..13 -> "Buenos días"
    in 14..20 -> "Buenas tardes"
    else -> "Buenas noches"
}

private val ESPANOL = Locale.forLanguageTag("es-ES")
private val formatoMesCorto = DateTimeFormatter.ofPattern("MMM", ESPANOL)
private val formatoDiaSemanaCorto = DateTimeFormatter.ofPattern("EEE", ESPANOL)

/** "DIC", "ENE"… para la insignia de calendario. */
fun LocalDate.mesCorto(): String = format(formatoMesCorto).removeSuffix(".").uppercase(ESPANOL).take(3)

/** "LUN", "MIÉ"… */
fun LocalDate.diaSemanaCorto(): String = format(formatoDiaSemanaCorto).removeSuffix(".").uppercase(ESPANOL).take(3)
