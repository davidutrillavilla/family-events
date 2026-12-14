package com.dutrilla.familyevents.data

import com.dutrilla.familyevents.model.Evento
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/**
 * Acceso a los eventos en Firestore, colección "eventos".
 *
 * Cada documento:
 *  - titulo: String
 *  - fecha: String en formato ISO ("2027-01-14"). Ordena bien como texto y no tiene
 *    problemas de zona horaria, porque un evento es un día, no un instante.
 *  - descripcion: String o null
 *  - creadoPor / creadoEn, actualizadoPor / actualizadoEn: quién y cuándo (hora del servidor)
 */
class EventosRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val coleccion = db.collection(COLECCION)

    /**
     * Eventos ordenados por fecha, en tiempo real: emite una lista nueva cada vez
     * que alguien crea o modifica un evento.
     */
    fun observarEventos(): Flow<List<Evento>> = callbackFlow {
        val registro = coleccion.orderBy(CAMPO_FECHA).addSnapshotListener { instantanea, error ->
            if (error != null) {
                close(error) // termina el Flow con el error (p. ej. sin permiso)
                return@addSnapshotListener
            }
            trySend(instantanea?.documents?.mapNotNull { it.aEvento() } ?: emptyList())
        }
        awaitClose { registro.remove() } // deja de escuchar cuando nadie observa
    }

    /** Usuario con sesión iniciada, en tiempo real (null al cerrar sesión). */
    fun observarUsuario(): Flow<FirebaseUser?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    suspend fun crear(titulo: String, fecha: LocalDate, descripcion: String?) {
        coleccion.add(
            mapOf(
                CAMPO_TITULO to titulo,
                CAMPO_FECHA to fecha.toString(),
                CAMPO_DESCRIPCION to descripcion,
                "creadoPor" to auth.currentUser?.email,
                "creadoEn" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun actualizar(evento: Evento) {
        coleccion.document(evento.id).update(
            mapOf(
                CAMPO_TITULO to evento.titulo,
                CAMPO_FECHA to evento.fecha.toString(),
                CAMPO_DESCRIPCION to evento.descripcion,
                "actualizadoPor" to auth.currentUser?.email,
                "actualizadoEn" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /** Convierte un documento en Evento; si le faltan datos o están mal, lo ignora (null). */
    private fun DocumentSnapshot.aEvento(): Evento? {
        val titulo = getString(CAMPO_TITULO) ?: return null
        val fecha = getString(CAMPO_FECHA)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return null
        return Evento(id, titulo, fecha, getString(CAMPO_DESCRIPCION))
    }

    private companion object {
        const val COLECCION = "eventos"
        const val CAMPO_TITULO = "titulo"
        const val CAMPO_FECHA = "fecha"
        const val CAMPO_DESCRIPCION = "descripcion"
    }
}
