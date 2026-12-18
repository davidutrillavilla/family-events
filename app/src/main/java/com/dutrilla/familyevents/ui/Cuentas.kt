package com.dutrilla.familyevents.ui

import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.TipoServicio
import kotlin.math.abs
import kotlin.math.min

/** Lo que ha puesto y lo que le toca pagar a un miembro. Importes en céntimos. */
data class SaldoMiembro(
    val email: String,
    val nombre: String,
    val pagado: Long,
    val corresponde: Long
) {
    /** Positivo: le deben. Negativo: debe. */
    val saldo: Long get() = pagado - corresponde
}

/** "[de] paga [centimos] a [para]" (emails). */
data class Transferencia(val de: String, val para: String, val centimos: Long)

/** Resultado del reparto a partes iguales de un evento. */
data class Cuentas(
    val total: Long,                  // lo que se reparte (solo gastos pagados por alguien de la familia)
    val saldos: List<SaldoMiembro>,   // en el orden de "miembros"
    val transferencias: List<Transferencia>,
    val sinEncargado: Long            // precios que no se pueden atribuir a nadie de la familia
)

/**
 * Reparte a partes iguales entre todos los [miembros] (email → nombre) lo que ha pagado
 * cada uno en las [fichas] (la suma de sus gastos), y calcula las transferencias para quedar en paz.
 *
 * - Un servicio puede tener gastos de varias personas. Un gasto sin persona (datos antiguos)
 *   o de alguien que no está en [miembros] va a [Cuentas.sinEncargado] y no entra en el reparto.
 * - Si no sale exacto, el céntimo sobrante va a los primeros miembros (100 € → 33,34 / 33,33 / 33,33).
 * - Devuelve null si no hay nada que repartir ni avisar, o si aún no se conocen los miembros.
 * Función pura: no usa Firebase ni Compose, así se puede probar con pruebas unitarias.
 */
fun calcularCuentas(fichas: List<FichaFecha>, miembros: Map<String, String>): Cuentas? {
    if (miembros.isEmpty()) return null

    val pagado = mutableMapOf<String, Long>() // email → céntimos
    var sinEncargado = 0L
    for (ficha in fichas) {
        for (tipo in TipoServicio.entries) {
            for (gasto in ficha.servicio(tipo).gastos) {
                val email = gasto.email?.lowercase()
                if (email != null && email in miembros) {
                    pagado[email] = (pagado[email] ?: 0L) + gasto.centimos
                } else {
                    sinEncargado += gasto.centimos
                }
            }
        }
    }

    val total = pagado.values.sum()
    if (total == 0L && sinEncargado == 0L) return null

    // Reparto a partes iguales al céntimo
    val n = miembros.size
    val base = total / n
    val sobrante = total % n // los primeros [sobrante] miembros pagan 1 céntimo más
    val saldos = miembros.entries.mapIndexed { i, (email, nombre) ->
        SaldoMiembro(
            email = email,
            nombre = nombre,
            pagado = pagado[email] ?: 0L,
            corresponde = base + if (i < sobrante) 1 else 0
        )
    }

    return Cuentas(total, saldos, transferenciasParaSaldar(saldos), sinEncargado)
}

/**
 * Quien más debe paga a quien más tiene que recibir, hasta que todos quedan a cero.
 * Con N personas salen como mucho N − 1 transferencias.
 */
private fun transferenciasParaSaldar(saldos: List<SaldoMiembro>): List<Transferencia> {
    // Copias mutables: [email, pendiente]
    val deudores = saldos.filter { it.saldo < 0 }
        .map { it.email to -it.saldo }.sortedByDescending { it.second }.toMutableList()
    val acreedores = saldos.filter { it.saldo > 0 }
        .map { it.email to it.saldo }.sortedByDescending { it.second }.toMutableList()

    val resultado = mutableListOf<Transferencia>()
    var d = 0
    var a = 0
    while (d < deudores.size && a < acreedores.size) {
        val (deudor, debe) = deudores[d]
        val (acreedor, recibe) = acreedores[a]
        val importe = min(debe, recibe)
        resultado += Transferencia(de = deudor, para = acreedor, centimos = importe)
        deudores[d] = deudor to debe - importe
        acreedores[a] = acreedor to recibe - importe
        if (deudores[d].second == 0L) d++
        if (acreedores[a].second == 0L) a++
    }
    return resultado
}

/** Saldo con signo para mostrar: "+60,20 €", "−30,10 €", "0,00 €". */
fun Long.aTextoSaldo(): String = when {
    this > 0 -> "+" + aTextoEuros()
    this < 0 -> "−" + abs(this).aTextoEuros()
    else -> aTextoEuros()
}
