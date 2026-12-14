package com.dutrilla.familyevents.ui

import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Servicio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CuentasTest {

    private val miembros = linkedMapOf(
        "david@x.com" to "David",
        "isabel@x.com" to "Isabel",
        "laura@x.com" to "Laura"
    )
    private val dia1 = LocalDate.of(2026, 12, 13)
    private val dia2 = LocalDate.of(2026, 12, 14)

    private fun pagado(encargado: String?, centimos: Long, descripcion: String = "x") =
        Servicio(descripcion, encargado, centimos)

    /** Comprueba que aplicando las transferencias todos quedan a cero. */
    private fun assertQuedanEnPaz(c: Cuentas) {
        val saldo = c.saldos.associate { it.email to it.saldo }.toMutableMap()
        c.transferencias.forEach {
            assertTrue("importe positivo", it.centimos > 0)
            saldo[it.de] = saldo.getValue(it.de) + it.centimos
            saldo[it.para] = saldo.getValue(it.para) - it.centimos
        }
        saldo.forEach { (email, s) -> assertEquals("saldo final de $email", 0L, s) }
        assertEquals("el reparto suma el total", c.total, c.saldos.sumOf { it.corresponde })
    }

    @Test
    fun unSoloPagador_losOtrosDosLePagan() {
        val fichas = listOf(
            FichaFecha(dia1, vermu = pagado("david@x.com", 6030), cena = pagado("david@x.com", 3000))
        )
        val c = calcularCuentas(fichas, miembros)!!

        assertEquals(9030L, c.total)
        assertEquals(listOf(6020L, -3010L, -3010L), c.saldos.map { it.saldo })
        assertEquals(
            listOf(
                Transferencia("isabel@x.com", "david@x.com", 3010),
                Transferencia("laura@x.com", "david@x.com", 3010)
            ),
            c.transferencias
        )
        assertQuedanEnPaz(c)
    }

    @Test
    fun variosPagadores_unaSolaTransferencia() {
        // Total 90 €: a cada uno 30 €. David puso 60, Isabel 30, Laura 0
        val fichas = listOf(
            FichaFecha(dia1, comida = pagado("david@x.com", 6000)),
            FichaFecha(dia2, cena = pagado("isabel@x.com", 3000))
        )
        val c = calcularCuentas(fichas, miembros)!!

        assertEquals(listOf(Transferencia("laura@x.com", "david@x.com", 3000)), c.transferencias)
        assertQuedanEnPaz(c)
    }

    @Test
    fun centimosQueNoSalenExactos_elSobranteVaALosPrimeros() {
        val fichas = listOf(FichaFecha(dia1, comida = pagado("laura@x.com", 10000)))
        val c = calcularCuentas(fichas, miembros)!!

        assertEquals(listOf(3334L, 3333L, 3333L), c.saldos.map { it.corresponde })
        assertQuedanEnPaz(c)
    }

    @Test
    fun todosPusieronLoMismo_nadieDebeNada() {
        val fichas = listOf(
            FichaFecha(
                dia1,
                vermu = pagado("david@x.com", 2000),
                comida = pagado("isabel@x.com", 2000),
                cena = pagado("laura@x.com", 2000)
            )
        )
        val c = calcularCuentas(fichas, miembros)!!

        assertTrue(c.transferencias.isEmpty())
        assertTrue(c.saldos.all { it.saldo == 0L })
    }

    @Test
    fun sinEncargadoOFueraDeMiembros_noEntraEnElReparto() {
        val fichas = listOf(
            FichaFecha(
                dia1,
                vermu = pagado(null, 1200),
                comida = pagado("primo@x.com", 500),
                cena = pagado("DAVID@x.com", 3000) // el email se compara en minúsculas
            )
        )
        val c = calcularCuentas(fichas, miembros)!!

        assertEquals(1700L, c.sinEncargado)
        assertEquals(3000L, c.total)
        assertEquals(3000L, c.saldos.first { it.nombre == "David" }.pagado)
        assertQuedanEnPaz(c)
    }

    @Test
    fun soloPreciosSinEncargado_hayAvisoPeroNoTransferencias() {
        val fichas = listOf(FichaFecha(dia1, vermu = pagado(null, 1200)))
        val c = calcularCuentas(fichas, miembros)

        assertNotNull(c)
        assertEquals(0L, c!!.total)
        assertEquals(1200L, c.sinEncargado)
        assertTrue(c.transferencias.isEmpty())
    }

    @Test
    fun sinPrecios_oSinMiembros_noHayCuentas() {
        val vacias = listOf(FichaFecha(dia1), FichaFecha(dia2, cena = Servicio("Pizzas", "david@x.com", null)))
        assertNull(calcularCuentas(vacias, miembros))

        val conPrecio = listOf(FichaFecha(dia1, cena = pagado("david@x.com", 3000)))
        assertNull(calcularCuentas(conPrecio, emptyMap()))
    }

    @Test
    fun casoMezclado_siempreQuedanEnPaz() {
        val fichas = listOf(
            FichaFecha(dia1, vermu = pagado("isabel@x.com", 1735), comida = pagado("laura@x.com", 8999)),
            FichaFecha(dia2, comida = pagado("david@x.com", 4250), cena = pagado("isabel@x.com", 6001))
        )
        val c = calcularCuentas(fichas, miembros)!!

        assertTrue("como mucho 2 transferencias", c.transferencias.size <= 2)
        assertQuedanEnPaz(c)
    }

    @Test
    fun aTextoSaldo_conSigno() {
        assertEquals("+60,20 €", 6020L.aTextoSaldo())
        assertEquals("−30,10 €", (-3010L).aTextoSaldo())
        assertEquals("0,00 €", 0L.aTextoSaldo())
    }
}
