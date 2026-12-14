package com.dutrilla.familyevents.ui

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formato de euros de la app: "1.234,50 €".
 * Patrón fijo (no el de moneda del sistema) para que salga igual en todos los móviles.
 */
private val formatoEuros = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.forLanguageTag("es-ES")))

/** Céntimos → "30,00 €". */
fun Long.aTextoEuros(): String = formatoEuros.format(BigDecimal.valueOf(this, 2)) + " €"

/** Céntimos → texto para editar en un campo: 1250 → "12,50". */
fun Long.aTextoEditable(): String = BigDecimal.valueOf(this, 2).toPlainString().replace('.', ',')

/** Un número de euros sin signo, con coma o punto y hasta 2 decimales: "12", "12,5", "12.50". */
private val PATRON_PRECIO = Regex("""\d{1,7}([.,]\d{1,2})?""")

/** ¿Es un precio válido? El texto vacío también vale: significa "sin precio". */
fun esPrecioValido(texto: String): Boolean = texto.isBlank() || PATRON_PRECIO.matches(texto.trim())

/**
 * Texto escrito por el usuario → céntimos. "12,50" → 1250; vacío → null (sin precio).
 * Comprobar antes con [esPrecioValido]: si no es válido, lanza IllegalArgumentException.
 */
fun precioACentimos(texto: String): Long? {
    if (texto.isBlank()) return null
    require(esPrecioValido(texto)) { "Precio no válido: $texto" }
    return BigDecimal(texto.trim().replace(',', '.')).movePointRight(2).longValueExact()
}
