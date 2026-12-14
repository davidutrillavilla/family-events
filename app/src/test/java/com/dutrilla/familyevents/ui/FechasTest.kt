package com.dutrilla.familyevents.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FechasTest {

    @Test
    fun textoFicha_muestraFechaCortaYDiaDeLaSemanaEnMayusculas() {
        assertEquals("03/08/26 LUNES", LocalDate.of(2026, 8, 3).textoFicha())
        assertEquals("04/08/26 MARTES", LocalDate.of(2026, 8, 4).textoFicha())
    }

    private fun dic2026(vararg dias: Int) = dias.map { LocalDate.of(2026, 12, it) }

    @Test
    fun textoDias_diaSueltoYTramoSeguido() {
        assertEquals("4 y 27 – 30 de diciembre de 2026", textoDias(dic2026(4, 27, 28, 29, 30)))
    }

    @Test
    fun textoDias_dosDiasSeguidos() {
        assertEquals("24 – 25 de diciembre de 2026", textoDias(dic2026(24, 25)))
    }

    @Test
    fun textoDias_variosDiasSueltos() {
        assertEquals("1, 8 y 24 de diciembre de 2026", textoDias(dic2026(1, 8, 24)))
    }

    @Test
    fun textoDias_desordenadosYRepetidos() {
        assertEquals("4 y 27 – 28 de diciembre de 2026", textoDias(dic2026(28, 4, 27, 4)))
    }

    @Test
    fun textoDias_tramoQueCruzaDeMes() {
        val dias = listOf(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2))
        assertEquals("30 de noviembre – 2 de diciembre de 2026", textoDias(dias))
    }

    @Test
    fun textoDias_distintosMesesMismoAno() {
        val dias = listOf(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 27), LocalDate.of(2026, 12, 2))
        assertEquals("4 y 27 de noviembre, 2 de diciembre de 2026", textoDias(dias))
    }

    @Test
    fun textoDias_tramoQueCruzaDeAno() {
        val dias = listOf(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1))
        assertEquals("31 de diciembre de 2026 – 1 de enero de 2027", textoDias(dias))
    }

    @Test
    fun textoDias_unSoloDiaYVacio() {
        assertEquals("14 de enero de 2027", textoDias(listOf(LocalDate.of(2027, 1, 14))))
        assertEquals("", textoDias(emptyList()))
    }

    @Test
    fun textoRango_unSoloDia() {
        val dia = LocalDate.of(2027, 1, 14)
        assertEquals("14 de enero de 2027", textoRango(dia, dia))
    }

    @Test
    fun textoRango_mismoMes() {
        assertEquals(
            "3 – 5 de agosto de 2026",
            textoRango(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 5))
        )
    }

    @Test
    fun textoRango_mismoAnoDistintoMes() {
        assertEquals(
            "30 de julio – 2 de agosto de 2026",
            textoRango(LocalDate.of(2026, 7, 30), LocalDate.of(2026, 8, 2))
        )
    }

    @Test
    fun textoRango_distintoAno() {
        assertEquals(
            "30 de diciembre de 2026 – 2 de enero de 2027",
            textoRango(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2))
        )
    }
}
