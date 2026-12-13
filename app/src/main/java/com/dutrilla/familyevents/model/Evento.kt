package com.dutrilla.familyevents.model

import java.time.LocalDate

data class Evento(
    val id: Int,
    val titulo: String,
    val fecha: LocalDate,
    val descripcion: String? = null
)

val eventosDePrueba = listOf(
    Evento(1, "Cumpleaños de la abuela", LocalDate.of(2027, 1, 14), "Comida en su casa"),
    Evento(2, "Cena de Reyes", LocalDate.of(2027, 1, 5)),
    Evento(3, "Viaje a la playa", LocalDate.of(2027, 7, 20), "Una semana en Cádiz")
)
