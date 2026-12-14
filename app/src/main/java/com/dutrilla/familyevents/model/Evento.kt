package com.dutrilla.familyevents.model

import java.time.LocalDate

/**
 * Un evento familiar que dura uno o varios días.
 * Cada día es una [FichaFecha]; las fichas se guardan aparte y se leen al abrir el evento.
 * [fechaInicio] y [fechaFin] son la primera y la última ficha, para ordenar.
 * [dias] son todos los días, ordenados, para el resumen de la lista sin leer las fichas
 * (vacía en eventos antiguos, creados antes de guardarla).
 * El [id] lo genera Firestore.
 */
data class Evento(
    val id: String,
    val titulo: String,
    val descripcion: String? = null,
    val fechaInicio: LocalDate,
    val fechaFin: LocalDate,
    val dias: List<LocalDate> = emptyList()
)

/** Un día del evento. El día de la semana no se guarda: se calcula a partir de [fecha]. */
data class FichaFecha(
    val fecha: LocalDate,
    val vermu: Servicio = Servicio(),
    val comida: Servicio = Servicio(),
    val cena: Servicio = Servicio()
) {
    /** El servicio de un tipo: ficha.servicio(TipoServicio.CENA) == ficha.cena */
    fun servicio(tipo: TipoServicio): Servicio = when (tipo) {
        TipoServicio.VERMU -> vermu
        TipoServicio.COMIDA -> comida
        TipoServicio.CENA -> cena
    }

    /** Suma de los precios de vermú, comida y cena (los vacíos cuentan 0). */
    fun totalCentimos(): Long = TipoServicio.entries.sumOf { servicio(it).precioCentimos ?: 0L }
}

/** Vermú, comida o cena de una ficha: qué es, quién se encarga y cuánto cuesta en total. */
data class Servicio(
    val descripcion: String = "",
    val encargado: String? = null,       // email de uno de los tres usuarios
    val precioCentimos: Long? = null     // precio total en céntimos (nunca Double para dinero)
)

/** Los tres servicios de una ficha y el nombre de su campo en Firestore. */
enum class TipoServicio(val campo: String, val nombre: String) {
    VERMU("vermu", "Vermú"),
    COMIDA("comida", "Comida"),
    CENA("cena", "Cena")
}

/** Solo para las vistas previas (@Preview): la app lee los eventos de Firestore. */
val eventosDePrueba = listOf(
    Evento("1", "Cumpleaños de la abuela", "Comida en su casa",
        LocalDate.of(2027, 1, 14), LocalDate.of(2027, 1, 14),
        listOf(LocalDate.of(2027, 1, 14))),
    Evento("2", "Navidades", null,
        LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 30),
        listOf(4, 27, 28, 29, 30).map { LocalDate.of(2026, 12, it) }),
    Evento("3", "Fiestas del pueblo", "Tres días en casa de los tíos",
        LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 5),
        listOf(3, 4, 5).map { LocalDate.of(2026, 8, it) })
)
