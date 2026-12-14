package com.dutrilla.familyevents.ui

import com.dutrilla.familyevents.model.Evento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CuandoTest {

    private fun d(mes: Int, dia: Int) = LocalDate.of(2026, mes, dia)
    private fun evento(id: String, vararg dias: LocalDate) =
        Evento(id, "Evento $id", null, dias.min(), dias.max(), dias.toList())

    private val navidades = evento("nav", d(12, 4), d(12, 27), d(12, 28), d(12, 29), d(12, 30))

    @Test
    fun momento_futuro_enCurso_pasado() {
        assertEquals(Momento.Futuro(3), navidades.momento(d(12, 1)))
        assertEquals(Momento.EnCurso(1, 5), navidades.momento(d(12, 4)))
        assertEquals(Momento.EnCurso(3, 5), navidades.momento(d(12, 28)))
        assertEquals(Momento.EnCurso(null, 5), navidades.momento(d(12, 15))) // hueco entre días
        assertEquals(Momento.Pasado, navidades.momento(d(12, 31)))
    }

    @Test
    fun texto_delMomento() {
        assertEquals("Mañana", Momento.Futuro(1).texto())
        assertEquals("En 5 días", Momento.Futuro(5).texto())
        assertEquals("En 3 semanas", Momento.Futuro(21).texto())
        assertEquals("En 4 meses", Momento.Futuro(120).texto())
        assertEquals("¡Es hoy!", Momento.EnCurso(1, 1).texto())
        assertEquals("Hoy · día 2 de 3", Momento.EnCurso(2, 3).texto())
        assertEquals("En curso", Momento.EnCurso(null, 5).texto())
        assertEquals("Celebrado", Momento.Pasado.texto())
    }

    @Test
    fun agrupar_destacadoProximosYPasados() {
        val pasado1 = evento("p1", d(8, 3), d(8, 5))
        val pasado2 = evento("p2", d(11, 1))
        val lejano = evento("lejano", d(12, 24))
        val cercano = evento("cercano", d(12, 16))
        val enCurso = evento("enCurso", d(12, 13), d(12, 17))

        val g = agruparEventos(listOf(pasado1, lejano, pasado2, cercano, enCurso), hoy = d(12, 14))

        assertEquals("enCurso", g.destacado?.id)
        assertEquals(listOf("cercano", "lejano"), g.proximos.map { it.id })
        assertEquals(listOf("p2", "p1"), g.pasados.map { it.id }) // el más reciente primero
    }

    @Test
    fun agrupar_sinEventosPorDelante_noHayDestacado() {
        val g = agruparEventos(listOf(evento("p", d(1, 1))), hoy = d(12, 14))
        assertNull(g.destacado)
        assertEquals(1, g.pasados.size)
    }

    @Test
    fun eventoAntiguoSinDias_usaElRango() {
        val antiguo = Evento("a", "Antiguo", null, d(8, 3), d(8, 5))
        assertEquals(3, antiguo.diasDelEvento().size)
        assertEquals(Momento.EnCurso(2, 3), antiguo.momento(d(8, 4)))
    }

    @Test
    fun saludo_segunLaHora() {
        assertEquals("Buenos días", saludo(9))
        assertEquals("Buenas tardes", saludo(17))
        assertEquals("Buenas noches", saludo(23))
        assertEquals("Buenas noches", saludo(3))
    }

    @Test
    fun mesYDiaCortos() {
        assertEquals("DIC", d(12, 14).mesCorto())
        assertEquals("ENE", LocalDate.of(2027, 1, 14).mesCorto())
        assertEquals("LUN", d(12, 14).diaSemanaCorto())
        assertEquals("MIÉ", d(12, 16).diaSemanaCorto())
    }
}
