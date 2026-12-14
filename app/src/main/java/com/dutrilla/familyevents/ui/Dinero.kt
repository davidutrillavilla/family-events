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
