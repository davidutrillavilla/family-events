package com.dutrilla.familyevents.data

import com.dutrilla.familyevents.model.Evento
import com.dutrilla.familyevents.model.FichaFecha
import com.dutrilla.familyevents.model.Gasto
import com.dutrilla.familyevents.model.Servicio
import com.dutrilla.familyevents.model.TipoServicio
import com.dutrilla.familyevents.model.gastosDelFormatoAntiguo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/**
 * Acceso a los eventos en Firestore.
 *
 * eventos/{idEvento}
 *   titulo, descripcion, fechaInicio, fechaFin  (fechas como texto ISO "2026-08-03")
 *   dias: lista de todas las fechas ISO, para el resumen de la lista sin leer las fichas
 *   creadoPor / creadoEn, actualizadoPor / actualizadoEn
 *
 * eventos/{idEvento}/fichas/{fecha ISO}       ← un documento por día; el id es la fecha
 *   vermu   { descripcion, gastos: [ { email, centimos }, ... ] }
 *   comida  { ... }
 *   cena    { ... }
 *   otros   { ... }   (no existe en fichas anteriores a "Otros")
 *   Formato antiguo, aún legible: { descripcion, encargado, precioCentimos }.
 *   Al guardar un servicio se reescribe entero, así que pasa al formato nuevo.
 *
 * Las fechas van como texto ISO: ordenan bien y no tienen problemas de zona horaria,
 * porque un día del evento es un día, no un instante.
 */
class EventosRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val eventos = db.collection(COLECCION_EVENTOS)

    private fun fichasDe(idEvento: String) =
        eventos.document(idEvento).collection(COLECCION_FICHAS)

    // ---------- Eventos ----------

    /** Eventos ordenados por su primera fecha, en tiempo real. */
    fun observarEventos(): Flow<List<Evento>> = callbackFlow {
        val registro = eventos.orderBy(CAMPO_FECHA_INICIO).addSnapshotListener { instantanea, error ->
            if (error != null) {
                close(error) // termina el Flow con el error (p. ej. sin permiso)
                return@addSnapshotListener
            }
            trySend(instantanea?.documents?.mapNotNull { it.aEvento() } ?: emptyList())
        }
        awaitClose { registro.remove() } // deja de escuchar cuando nadie observa
    }

    /** Crea el evento y una ficha vacía por cada fecha, todo o nada (batch). */
    suspend fun crearEvento(titulo: String, descripcion: String?, fechas: List<LocalDate>) {
        val dias = fechas.distinct().sorted()
        require(dias.isNotEmpty()) { "Un evento necesita al menos una fecha" }

        val refEvento = eventos.document() // id nuevo generado por Firestore
        val lote = db.batch()
        lote.set(
            refEvento,
            datosEvento(titulo, descripcion, dias) + mapOf(
                "creadoPor" to auth.currentUser?.email,
                "creadoEn" to FieldValue.serverTimestamp()
            )
        )
        dias.forEach { dia -> lote.set(refEvento.collection(COLECCION_FICHAS).document(dia.toString()), fichaVacia()) }
        lote.commit().await()
    }

    /**
     * Cambia título y descripción y sincroniza las fechas:
     * crea fichas vacías para los días nuevos y BORRA las de los días quitados (con sus datos).
     */
    suspend fun actualizarEvento(
        idEvento: String,
        titulo: String,
        descripcion: String?,
        fechas: List<LocalDate>
    ) {
        val dias = fechas.distinct().sorted()
        require(dias.isNotEmpty()) { "Un evento necesita al menos una fecha" }

        val refEvento = eventos.document(idEvento)
        val existentes = fichasDe(idEvento).get().await().documents.map { it.id }.toSet()
        val nuevas = dias.map { it.toString() }.toSet()

        val lote = db.batch()
        lote.update(
            refEvento,
            datosEvento(titulo, descripcion, dias) + mapOf(
                "actualizadoPor" to auth.currentUser?.email,
                "actualizadoEn" to FieldValue.serverTimestamp()
            )
        )
        (nuevas - existentes).forEach { lote.set(fichasDe(idEvento).document(it), fichaVacia()) }
        (existentes - nuevas).forEach { lote.delete(fichasDe(idEvento).document(it)) }
        lote.commit().await()
    }

    /**
     * Borra el evento con todas sus fichas, todo o nada (batch).
     * Firestore NO borra en cascada: si solo se borrara el evento, sus fichas quedarían huérfanas.
     */
    suspend fun borrarEvento(idEvento: String) {
        val fichas = fichasDe(idEvento).get().await().documents
        val lote = db.batch()
        fichas.forEach { lote.delete(it.reference) }
        lote.delete(eventos.document(idEvento))
        lote.commit().await()
    }

    // ---------- Fichas ----------

    /** Fichas de un evento ordenadas por fecha, en tiempo real. */
    fun observarFichas(idEvento: String): Flow<List<FichaFecha>> = callbackFlow {
        val registro = fichasDe(idEvento)
            .orderBy(FieldPath.documentId()) // el id es la fecha ISO: ordena por fecha
            .addSnapshotListener { instantanea, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(instantanea?.documents?.mapNotNull { it.aFicha() } ?: emptyList())
            }
        awaitClose { registro.remove() }
    }

    /**
     * Guarda solo un servicio (vermú, comida o cena) de una ficha.
     * Así, si dos personas editan servicios distintos del mismo día a la vez, no se pisan.
     */
    suspend fun guardarServicio(idEvento: String, fecha: LocalDate, tipo: TipoServicio, servicio: Servicio) {
        fichasDe(idEvento).document(fecha.toString()).update(
            mapOf(
                tipo.campo to servicio.aMapa(),
                "actualizadoPor" to auth.currentUser?.email,
                "actualizadoEn" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /** Usuario con sesión iniciada, en tiempo real (null al cerrar sesión). */
    fun observarUsuario(): Flow<FirebaseUser?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    // ---------- Conversión entre objetos y documentos ----------

    private fun datosEvento(titulo: String, descripcion: String?, diasOrdenados: List<LocalDate>) = mapOf(
        CAMPO_TITULO to titulo,
        CAMPO_DESCRIPCION to descripcion,
        CAMPO_FECHA_INICIO to diasOrdenados.first().toString(),
        CAMPO_FECHA_FIN to diasOrdenados.last().toString(),
        CAMPO_DIAS to diasOrdenados.map { it.toString() }
    )

    private fun fichaVacia() = TipoServicio.entries.associate { it.campo to Servicio().aMapa() }

    private fun Servicio.aMapa() = mapOf(
        "descripcion" to descripcion,
        "gastos" to gastos.map { mapOf("email" to it.email, "centimos" to it.centimos) }
    )

    /** Documento → Evento; si le faltan datos o tiene el formato antiguo, se ignora (null). */
    private fun DocumentSnapshot.aEvento(): Evento? {
        val titulo = getString(CAMPO_TITULO) ?: return null
        val inicio = getString(CAMPO_FECHA_INICIO)?.aFecha() ?: return null
        val fin = getString(CAMPO_FECHA_FIN)?.aFecha() ?: inicio
        // Lista de textos ISO; en eventos antiguos no existe y queda vacía
        val dias = (get(CAMPO_DIAS) as? List<*>).orEmpty()
            .mapNotNull { (it as? String)?.aFecha() }
            .sorted()
        return Evento(id, titulo, getString(CAMPO_DESCRIPCION), inicio, fin, dias)
    }

    private fun DocumentSnapshot.aFicha(): FichaFecha? {
        val fecha = id.aFecha() ?: return null
        return FichaFecha(
            fecha = fecha,
            vermu = aServicio(TipoServicio.VERMU),
            comida = aServicio(TipoServicio.COMIDA),
            cena = aServicio(TipoServicio.CENA),
            // Las fichas anteriores a "Otros" no tienen el campo: sale vacío
            otros = aServicio(TipoServicio.OTROS)
        )
    }

    private fun DocumentSnapshot.aServicio(tipo: TipoServicio): Servicio {
        val campo = tipo.campo
        // Firestore devuelve la lista como List<Map<String, Any?>> y los números como Long
        val gastos = (get("$campo.gastos") as? List<*>)
            ?.mapNotNull { elemento ->
                val mapa = elemento as? Map<*, *> ?: return@mapNotNull null
                val centimos = (mapa["centimos"] as? Number)?.toLong() ?: return@mapNotNull null
                Gasto(mapa["email"] as? String, centimos)
            }
            // Sin lista de gastos: ficha del formato antiguo (encargado + precio total)
            ?: gastosDelFormatoAntiguo(getString("$campo.encargado"), getLong("$campo.precioCentimos"))
        return Servicio(getString("$campo.descripcion") ?: "", gastos)
    }

    private fun String.aFecha(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

    private companion object {
        const val COLECCION_EVENTOS = "eventos"
        const val COLECCION_FICHAS = "fichas"
        const val CAMPO_TITULO = "titulo"
        const val CAMPO_DESCRIPCION = "descripcion"
        const val CAMPO_FECHA_INICIO = "fechaInicio"
        const val CAMPO_FECHA_FIN = "fechaFin"
        const val CAMPO_DIAS = "dias"
    }
}
