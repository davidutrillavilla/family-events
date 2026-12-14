package com.dutrilla.familyevents.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ESPANOL: Locale = Locale.forLanguageTag("es-ES")

/** Formato de fecha de la app: "14 de enero de 2027". */
val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ESPANOL)

private val formatoDiaMes = DateTimeFormatter.ofPattern("d 'de' MMMM", ESPANOL)
private val formatoFicha = DateTimeFormatter.ofPattern("dd/MM/yy EEEE", ESPANOL)

/** Cabecera de una ficha: "03/08/26 LUNES". El día de la semana sale de la fecha. */
fun LocalDate.textoFicha(): String = format(formatoFicha).uppercase(ESPANOL)

/**
 * Rango de un evento:
 *  - un día:            "14 de enero de 2027"
 *  - mismo mes:         "3 – 5 de agosto de 2026"
 *  - mismo año:         "30 de julio – 2 de agosto de 2026"
 *  - años distintos:    "30 de diciembre de 2026 – 2 de enero de 2027"
 */
fun textoRango(inicio: LocalDate, fin: LocalDate): String = when {
    inicio == fin -> inicio.format(formatoFecha)
    inicio.year == fin.year && inicio.month == fin.month ->
        "${inicio.dayOfMonth} – ${fin.format(formatoFecha)}"
    inicio.year == fin.year -> "${inicio.format(formatoDiaMes)} – ${fin.format(formatoFecha)}"
    else -> "${inicio.format(formatoFecha)} – ${fin.format(formatoFecha)}"
}

private val formatoMes = DateTimeFormatter.ofPattern("MMMM", ESPANOL)

/**
 * Resumen de los días de un evento, agrupando los días seguidos:
 *  - [4, 27, 28, 29, 30 dic 2026]   → "4 y 27 – 30 de diciembre de 2026"
 *  - [24, 31 dic 2026]              → "24 y 31 de diciembre de 2026"
 *  - [30 nov, 1, 2 dic 2026]        → "30 de noviembre – 2 de diciembre de 2026"
 *  - [31 dic 2026, 1 ene 2027]      → "31 de diciembre de 2026 – 1 de enero de 2027"
 */
fun textoDias(dias: List<LocalDate>): String {
    val tramos = tramosSeguidos(dias)
    if (tramos.isEmpty()) return ""

    // Años distintos: cada tramo con su fecha completa
    if (tramos.first().first.year != tramos.last().second.year) {
        return unirConY(tramos.map { (inicio, fin) ->
            if (inicio == fin) inicio.format(formatoFecha)
            else "${inicio.format(formatoFecha)} – ${fin.format(formatoFecha)}"
        })
    }

    // Mismo año: se juntan los tramos de un mismo mes ("4 y 27 – 30 de diciembre")
    val trozos = mutableListOf<String>()
    var i = 0
    while (i < tramos.size) {
        val (inicio, fin) = tramos[i]
        if (inicio.month != fin.month) {
            // Tramo que cruza de mes: "30 de noviembre – 2 de diciembre"
            trozos += "${inicio.format(formatoDiaMes)} – ${fin.format(formatoDiaMes)}"
            i++
            continue
        }
        val delMes = mutableListOf<Pair<LocalDate, LocalDate>>()
        while (i < tramos.size && tramos[i].first.month == inicio.month && tramos[i].second.month == inicio.month) {
            delMes += tramos[i]
            i++
        }
        val numeros = delMes.map { (a, b) -> if (a == b) "${a.dayOfMonth}" else "${a.dayOfMonth} – ${b.dayOfMonth}" }
        trozos += "${unirConY(numeros)} de ${inicio.format(formatoMes)}"
    }
    return "${trozos.joinToString(", ")} de ${tramos.first().first.year}"
}

/** Agrupa los días en tramos de días seguidos: (inicio, fin) de cada tramo. */
private fun tramosSeguidos(dias: List<LocalDate>): List<Pair<LocalDate, LocalDate>> {
    val tramos = mutableListOf<Pair<LocalDate, LocalDate>>()
    for (dia in dias.distinct().sorted()) {
        val ultimo = tramos.lastOrNull()
        if (ultimo != null && ultimo.second.plusDays(1) == dia) {
            tramos[tramos.lastIndex] = ultimo.first to dia // alarga el tramo
        } else {
            tramos += dia to dia // empieza un tramo nuevo
        }
    }
    return tramos
}

/** ["4", "6", "8"] → "4, 6 y 8" */
private fun unirConY(partes: List<String>): String =
    if (partes.size <= 1) partes.joinToString("")
    else partes.dropLast(1).joinToString(", ") + " y " + partes.last()

// El DatePicker de Material trabaja con milisegundos en UTC, no con LocalDate

fun LocalDate.aMillisUtc(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.aLocalDateUtc(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
