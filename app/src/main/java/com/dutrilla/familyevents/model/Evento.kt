package com.dutrilla.familyevents.model

import java.time.LocalDate

/** Un evento familiar. El [id] lo genera Firestore (texto). */
data class Evento(
    val id: String,
    val titulo: String,
    val fecha: LocalDate,
    val descripcion: String? = null
)

/** Solo para las vistas previas (@Preview): la app lee los eventos de Firestore. */
val eventosDePrueba = listOf(
    Evento("1", "Cumpleaños de la abuela", LocalDate.of(2027, 1, 14), "Comida en su casa"),
    Evento("2", "Cena de Reyes", LocalDate.of(2027, 1, 5)),
    Evento("3", "Viaje a la playa", LocalDate.of(2027, 7, 20), "Una semana en Cádiz")
)
