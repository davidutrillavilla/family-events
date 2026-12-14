package com.dutrilla.familyevents.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Miembros de la familia, colección "miembros" de Firestore.
 * Cada documento: id = email del usuario, campo "nombre".
 * Se mantienen desde la consola de Firebase; la app solo los lee.
 */
class MiembrosRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /** Mapa email → nombre, en tiempo real, ordenado por nombre. */
    fun observarMiembros(): Flow<Map<String, String>> = callbackFlow {
        val registro = db.collection(COLECCION).addSnapshotListener { instantanea, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val miembros = instantanea?.documents.orEmpty()
                .mapNotNull { doc -> doc.getString(CAMPO_NOMBRE)?.let { nombre -> doc.id.lowercase() to nombre } }
                .sortedBy { (_, nombre) -> nombre }
                .toMap() // LinkedHashMap: conserva el orden por nombre
            trySend(miembros)
        }
        awaitClose { registro.remove() }
    }

    private companion object {
        const val COLECCION = "miembros"
        const val CAMPO_NOMBRE = "nombre"
    }
}
