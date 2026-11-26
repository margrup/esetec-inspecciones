package com.example.inspectrack.data.repository

import android.util.Log
import com.example.inspectrack.data.firestore.Firestore
import com.example.inspectrack.data.firestore.aMapaFirestore
import com.example.inspectrack.data.firestore.aTrabajo
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/**
 * Trabajos en la colección "trabajos" de Firestore.
 *
 * - Las lecturas en vivo usan snapshot listeners: con la caché persistente, sin conexión devuelven
 *   lo último sincronizado y se actualizan solas al volver la conexión.
 * - Las escrituras NO esperan al servidor: Firestore las aplica en la caché local al instante y las
 *   encola hasta que haya conexión. Si se esperara el `await()`, la app quedaría colgada offline.
 */
class FirestoreTrabajoRepository(
    private val firestore: FirebaseFirestore,
    private val authRepository: AuthRepository
) : TrabajoRepository {

    private val coleccion get() = firestore.collection(Firestore.TRABAJOS)

    override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> =
        // El filtro por inspectorId es obligatorio: las reglas rechazan la consulta si un inspector no lo pone.
        observarConsulta(coleccion.whereEqualTo(Firestore.CAMPO_INSPECTOR_ID, inspectorId))

    override fun observarTodos(): Flow<List<Trabajo>> = observarConsulta(coleccion)

    override suspend fun obtener(id: String): Trabajo? = try {
        coleccion.document(id).get().await().aTrabajo()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(Firestore.TAG, "No se pudo leer el trabajo $id", e)
        null
    }

    override suspend fun obtenerPorPit(nroPit: String): Trabajo? = try {
        val usuario = authRepository.usuarioActual.first()
        if (usuario?.rol == Rol.INSPECTOR) {
            // Las reglas solo dejan leer al inspector sus trabajos o los PIT de origen de los suyos,
            // y rechazan una consulta que no filtre por eso. Primero los de origen (que pueden ser
            // de otro inspector) y, si no, uno propio con ese PIT.
            coleccion.whereArrayContains(Firestore.CAMPO_LECTORES_HISTORIAL, usuario.id)
                .get()
                .await()
                .documents
                .firstOrNull { it.getString(Firestore.CAMPO_NRO_PIT) == nroPit }
                ?.aTrabajo()
                ?: primeroDe(
                    coleccion.whereEqualTo(Firestore.CAMPO_NRO_PIT, nroPit)
                        .whereEqualTo(Firestore.CAMPO_INSPECTOR_ID, usuario.id)
                )
        } else {
            primeroDe(coleccion.whereEqualTo(Firestore.CAMPO_NRO_PIT, nroPit))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(Firestore.TAG, "No se pudo buscar el trabajo con PIT $nroPit", e)
        null
    }

    override suspend fun permitirLecturaHistorial(nroPitOrigen: String, inspectorId: String) {
        try {
            // Lo hace el supervisor, que puede consultar todos los trabajos.
            val documentos = coleccion.whereEqualTo(Firestore.CAMPO_NRO_PIT, nroPitOrigen)
                .get()
                .await()
                .documents
            documentos.forEach { doc ->
                doc.reference
                    .update(Firestore.CAMPO_LECTORES_HISTORIAL, FieldValue.arrayUnion(inspectorId))
                    .addOnFailureListener { e ->
                        Log.e(Firestore.TAG, "No se pudo habilitar el historial del PIT $nroPitOrigen", e)
                    }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(Firestore.TAG, "No se pudo buscar el PIT de origen $nroPitOrigen", e)
        }
    }

    private suspend fun primeroDe(consulta: Query): Trabajo? =
        consulta.limit(1).get().await().documents.firstOrNull()?.aTrabajo()

    override suspend fun guardar(trabajo: Trabajo) {
        // merge: no borra campos que no están en el modelo (lectoresHistorial). Además, cuando el
        // inspector completa un trabajo, el único campo que cambia es "estado", como piden las reglas.
        coleccion.document(trabajo.id)
            .set(trabajo.aMapaFirestore(), SetOptions.merge())
            .addOnFailureListener { e ->
                // Llega acá si el servidor rechaza la escritura (por ejemplo, por las reglas).
                Log.e(Firestore.TAG, "El servidor rechazó guardar el trabajo ${trabajo.id}", e)
            }
    }

    private fun observarConsulta(consulta: Query): Flow<List<Trabajo>> = callbackFlow {
        val registro = consulta.addSnapshotListener { snapshot, error ->
            if (error != null) {
                // Un listener con error ya no recibe más datos. Se muestra la lista vacía y se cierra el
                // Flow sin excepción, para que la pantalla no se cuelgue ni la app se cierre.
                Log.e(Firestore.TAG, "Error escuchando trabajos", error)
                trySend(emptyList())
                close()
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.documents.mapNotNull { it.aTrabajo() })
            }
        }
        awaitClose { registro.remove() }
    }
}
