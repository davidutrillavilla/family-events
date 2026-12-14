package com.dutrilla.familyevents.ui

import org.junit.Assert.assertEquals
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
}
