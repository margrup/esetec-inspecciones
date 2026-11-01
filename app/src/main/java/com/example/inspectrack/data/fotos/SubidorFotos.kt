package com.example.inspectrack.data.fotos

import android.net.Uri
import android.util.Log
import com.example.inspectrack.data.firestore.Firestore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Sube a Storage las fotos pendientes de un resultado. Lo ejecuta [SubirFotosWorker].
 *
 * Para cada foto: sube resultados/{trabajoId}/{nombre}.jpg, guarda la URL en el campo
 * fotos.{nombre} del documento resultados/{trabajoId} y, recién cuando el servidor de Firestore
 * confirmó esa escritura, borra el archivo local. Si algo falla, el archivo queda y se reintenta.
 */
class SubidorFotos(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val auth: FirebaseAuth,
    private val almacen: AlmacenLocalFotos
) {

    /** @return true si ya no queda ninguna foto de [nombres] por subir; false si hay que reintentar. */
    suspend fun subirPendientes(trabajoId: String, nombres: List<String>): Boolean {
        if (auth.currentUser == null) {
            Log.w(TAG, "No hay sesión iniciada; las fotos de $trabajoId se suben cuando vuelva a entrar")
            return false
        }

        var todasSubidas = true
        for (nombre in nombres) {
            val archivo = almacen.archivo(trabajoId, nombre)
            // Si el archivo ya no está, es porque se subió y confirmó en un intento anterior.
            if (!archivo.exists()) continue

            try {
                val referencia = storage.reference.child("${Firestore.RESULTADOS}/$trabajoId/$nombre.jpg")
                withTimeout(TIEMPO_MAXIMO_MS) {
                    referencia.putFile(Uri.fromFile(archivo), storageMetadata { contentType = "image/jpeg" }).await()
                    val url = referencia.downloadUrl.await().toString()

                    // await(): espera la confirmación del servidor, no solo la escritura en la caché local.
                    firestore.collection(Firestore.RESULTADOS).document(trabajoId)
                        .update(FieldPath.of(Firestore.CAMPO_FOTOS, nombre), url)
                        .await()
                }
                if (!archivo.delete()) Log.w(TAG, "Foto $nombre subida, pero no se pudo borrar el archivo local")
                Log.i(TAG, "Foto $nombre del trabajo $trabajoId subida")
            } catch (e: CancellationException) {
                // WorkManager detuvo el trabajo (por ejemplo, se cortó la red): reintenta más tarde.
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo subir la foto $nombre del trabajo $trabajoId; se reintenta", e)
                todasSubidas = false
            }
        }
        return todasSubidas
    }

    private companion object {
        const val TAG = "InspecTrackFotos"
        const val TIEMPO_MAXIMO_MS = 2 * 60 * 1000L
    }
}
