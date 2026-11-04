package com.example.inspectrack.data.demo

import android.util.Log
import com.example.inspectrack.data.firestore.Firestore
import com.example.inspectrack.data.firestore.aMapaFirestore
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.time.Instant

/**
 * Solo para builds debug: sube a Firestore los mismos trabajos de prueba que usan los Fake,
 * asignados al inspector de demo, más el resultado rechazado del PIT 2600034871.
 *
 * Los documentos usan ids fijos ("demo-1" … "demo-6"), así que apretar el botón de nuevo
 * los pisa con vencimientos recalculados en vez de duplicarlos.
 */
class CargadorDatosDemo(private val firestore: FirebaseFirestore) {

    private class InspectorDemo(val uid: String, val nombre: String)

    suspend fun cargar(): Result<String> = try {
        val inspector = buscarInspectorDemo().getOrElse { return Result.failure(it) }

        val ahora = Instant.now()
        val trabajos = DatosDemo.trabajos(ahora, inspector.uid, PREFIJO_ID)
        val resultados = DatosDemo.resultados(ahora, inspector.uid, PREFIJO_ID)

        val batch = firestore.batch()
        trabajos.forEach { trabajo ->
            batch.set(firestore.collection(Firestore.TRABAJOS).document(trabajo.id), trabajo.aMapaFirestore())
        }
        resultados.forEach { resultado ->
            batch.set(
                firestore.collection(Firestore.RESULTADOS).document(resultado.trabajoId),
                resultado.aMapaFirestore()
            )
        }
        batch.commit().await()

        Result.success("Listo: ${trabajos.size} trabajos y ${resultados.size} resultados de demo para ${inspector.nombre}.")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(Firestore.TAG, "Error cargando datos de demo", e)
        Result.failure(IllegalStateException(mensajeDeError(e)))
    }

    /**
     * Busca en "usuarios" el inspector de demo. Los perfiles no tienen email obligatorio, así que
     * primero busca uno con email = inspector@demo.com y, si no hay, usa el único inspector que exista.
     */
    private suspend fun buscarInspectorDemo(): Result<InspectorDemo> {
        // Source.SERVER: sin conexión falla enseguida, en vez de usar una caché vacía o vieja.
        val inspectores = firestore.collection(Firestore.USUARIOS)
            .whereEqualTo(Firestore.CAMPO_ROL, "INSPECTOR")
            .get(Source.SERVER)
            .await()
            .documents

        val elegido = inspectores.firstOrNull {
            it.getString(Firestore.CAMPO_EMAIL).equals(EMAIL_INSPECTOR_DEMO, ignoreCase = true)
        } ?: inspectores.singleOrNull()

        if (elegido == null) {
            val mensaje = if (inspectores.isEmpty()) {
                "No hay ningún usuario con rol INSPECTOR en la colección usuarios."
            } else {
                "Hay ${inspectores.size} inspectores. Agregale el campo email = $EMAIL_INSPECTOR_DEMO " +
                    "al perfil del inspector de demo para saber cuál usar."
            }
            return Result.failure(IllegalStateException(mensaje))
        }
        return Result.success(
            InspectorDemo(uid = elegido.id, nombre = elegido.getString(Firestore.CAMPO_NOMBRE) ?: EMAIL_INSPECTOR_DEMO)
        )
    }

    private fun mensajeDeError(e: Exception): String = when {
        e is FirebaseNetworkException ||
            (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE) ->
            "Sin conexión: los datos de demo necesitan Internet."
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permiso denegado. ¿Publicaste las reglas nuevas y tu usuario tiene rol SUPERVISOR?"
        else -> "No se pudieron cargar los datos de demo. Mirá el logcat (${Firestore.TAG})."
    }

    private companion object {
        const val EMAIL_INSPECTOR_DEMO = "inspector@demo.com"
        const val PREFIJO_ID = "demo-"
    }
}
