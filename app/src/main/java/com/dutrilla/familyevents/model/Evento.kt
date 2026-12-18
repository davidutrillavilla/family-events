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
    val cena: Servicio = Servicio(),
    val otros: Servicio = Servicio()     // tarta, bebidas, regalos…: opcional
) {
    /** El servicio de un tipo: ficha.servicio(TipoServicio.CENA) == ficha.cena */
    fun servicio(tipo: TipoServicio): Servicio = when (tipo) {
        TipoServicio.VERMU -> vermu
        TipoServicio.COMIDA -> comida
        TipoServicio.CENA -> cena
        TipoServicio.OTROS -> otros
    }

    /** Suma de los precios de todos los servicios, "Otros" incluido (los vacíos cuentan 0). */
    fun totalCentimos(): Long = TipoServicio.entries.sumOf { servicio(it).totalCentimos }
}

/**
 * Vermú, comida, cena u otros de una ficha: qué es y lo que ha pagado cada uno.
 * Pueden pagar varias personas (p. ej. David la carne y Laura el vino).
 */
data class Servicio(
    val descripcion: String = "",
    val gastos: List<Gasto> = emptyList()
) {
    /** Precio del servicio: la suma de sus gastos. */
    val totalCentimos: Long get() = gastos.sumOf { it.centimos }

    fun estaVacio() = descripcion.isBlank() && gastos.isEmpty()
}

/**
 * Lo que ha pagado una persona en un servicio.
 * [email] null: no se sabe quién (solo en datos antiguos sin encargado); no entra en el reparto.
 * Importe en céntimos: nunca Double para dinero.
 */
data class Gasto(val email: String?, val centimos: Long)

/**
 * Formato antiguo (un encargado y un precio total) → lista de gastos.
 * Las fichas guardadas antes de los gastos se leen así: el encargado pagó todo el precio.
 */
fun gastosDelFormatoAntiguo(encargado: String?, precioCentimos: Long?): List<Gasto> =
    if (precioCentimos == null || precioCentimos == 0L) emptyList()
    else listOf(Gasto(encargado, precioCentimos))

/**
 * Los servicios de una ficha y el nombre de su campo en Firestore.
 * [opcional]: no cuenta en el progreso "N de 3 organizados" y en el detalle
 * solo se muestra si tiene algo. Sí entra en el total y en las cuentas.
 */
enum class TipoServicio(val campo: String, val nombre: String, val opcional: Boolean = false) {
    VERMU("vermu", "Vermú"),
    COMIDA("comida", "Comida"),
    CENA("cena", "Cena"),
    OTROS("otros", "Otros", opcional = true)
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
