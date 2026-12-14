package com.dutrilla.familyevents.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DineroTest {

    @Test
    fun aTextoEuros_formatoEspanol() {
        assertEquals("30,00 €", 3000L.aTextoEuros())
        assertEquals("12,50 €", 1250L.aTextoEuros())
        assertEquals("0,05 €", 5L.aTextoEuros())
        assertEquals("1.234,56 €", 123456L.aTextoEuros())
        assertEquals("0,00 €", 0L.aTextoEuros())
    }

    @Test
    fun aTextoEditable_conComa() {
        assertEquals("12,50", 1250L.aTextoEditable())
        assertEquals("30,00", 3000L.aTextoEditable())
        assertEquals("0,05", 5L.aTextoEditable())
    }

    @Test
    fun precioACentimos_aceptaComaPuntoYEnteros() {
        assertEquals(1250L, precioACentimos("12,50"))
        assertEquals(1250L, precioACentimos("12.50"))
        assertEquals(1250L, precioACentimos("12,5"))
        assertEquals(3000L, precioACentimos("30"))
        assertEquals(5L, precioACentimos("0,05"))
        assertEquals(1250L, precioACentimos(" 12,50 "))
    }

    @Test
    fun precioACentimos_vacioEsSinPrecio() {
        assertNull(precioACentimos(""))
        assertNull(precioACentimos("   "))
    }

    @Test
    fun esPrecioValido_rechazaFormatosIncorrectos() {
        assertTrue(esPrecioValido(""))
        assertTrue(esPrecioValido("12,50"))
        assertFalse(esPrecioValido("-5"))
        assertFalse(esPrecioValido("12,505"))
        assertFalse(esPrecioValido("12,"))
        assertFalse(esPrecioValido("1.234,50")) // sin separador de miles al escribir
        assertFalse(esPrecioValido("doce"))
        assertFalse(esPrecioValido("12 €"))
    }

    /** Ida y vuelta: lo que se muestra para editar se vuelve a leer igual. */
    @Test
    fun aTextoEditable_yPrecioACentimos_sonInversos() {
        listOf(0L, 5L, 1250L, 3000L, 123456L).forEach {
            assertEquals(it, precioACentimos(it.aTextoEditable()))
        }
    }
}
