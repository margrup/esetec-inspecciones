package com.example.inspectrack.data.firestore

import android.util.Log
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Foto
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/** Nombres de colecciones y campos en Firestore, en un solo lugar (deben coincidir con firestore.rules). */
internal object Firestore {
    const val TAG = "InspecTrackFirestore"

    const val TRABAJOS = "trabajos"
    const val RESULTADOS = "resultados"
    const val USUARIOS = "usuarios"

    const val CAMPO_INSPECTOR_ID = "inspectorId"
    const val CAMPO_NRO_PIT = "nroPit"
    const val CAMPO_ROL = "rol"
    const val CAMPO_EMAIL = "email"
    const val CAMPO_NOMBRE = "nombre"
}

// ---------- Trabajo ----------

/** Documento de "trabajos/{id}". El id del documento es [Trabajo.id], por eso no se guarda como campo. */
internal fun Trabajo.aMapaFirestore(): Map<String, Any?> = mapOf(
    "nroPit" to nroPit,
    "pitOrigen" to pitOrigen,
    "servicio" to servicio,
    "tipoPedido" to tipoPedido,
    "direccion" to direccion,
    "entreCalles" to entreCalles,
    "partido" to partido,
    "cliente" to cliente,
    "nroCliente" to nroCliente,
    "telefonos" to telefonos,
    "representanteTecnico" to representanteTecnico,
    "vencimiento" to Timestamp(vencimiento),
    "estado" to estado.name,
    "inspectorId" to inspectorId,
    "latitud" to latitud,
    "longitud" to longitud
)

/** Devuelve null (y lo registra en el log) si el documento no existe o le faltan campos obligatorios. */
internal fun DocumentSnapshot.aTrabajo(): Trabajo? {
    if (!exists()) return null
    return try {
        Trabajo(
            id = id,
            nroPit = getString("nroPit") ?: return invalido("nroPit"),
            pitOrigen = getString("pitOrigen"),
            servicio = getString("servicio").orEmpty(),
            tipoPedido = getString("tipoPedido").orEmpty(),
            direccion = getString("direccion") ?: return invalido("direccion"),
            entreCalles = getString("entreCalles"),
            partido = getString("partido"),
            cliente = getString("cliente"),
            nroCliente = getString("nroCliente"),
            telefonos = (get("telefonos") as? List<*>)?.filterIsInstance<String>().orEmpty(),
            representanteTecnico = getString("representanteTecnico"),
            vencimiento = getTimestamp("vencimiento")?.toInstant() ?: return invalido("vencimiento"),
            estado = getString("estado")?.let { v -> EstadoTrabajo.entries.find { it.name == v } }
                ?: return invalido("estado"),
            inspectorId = getString("inspectorId"),
            latitud = getDouble("latitud"),
            longitud = getDouble("longitud")
        )
    } catch (e: RuntimeException) {
        // Por ejemplo, un campo cargado a mano con el tipo equivocado (texto en vez de fecha).
        Log.w(Firestore.TAG, "Trabajo ${reference.path} con datos inválidos; se ignora", e)
        null
    }
}

// ---------- Resultado ----------

/**
 * Documento de "resultados/{trabajoId}": hay un resultado por trabajo.
 * El estado de sincronización no se guarda: se calcula al leer (ver [aResultado]).
 * Por ahora solo se guardan las fotos que ya tienen URL remota; la subida a Storage es la próxima etapa.
 */
internal fun Resultado.aMapaFirestore(): Map<String, Any?> = mapOf(
    "trabajoId" to trabajoId,
    "inspectorId" to inspectorId,
    "veredicto" to veredicto.name,
    "observaciones" to observaciones,
    "fecha" to Timestamp(fecha),
    "fotos" to fotos.mapNotNull { it.urlRemota }
)

/**
 * [Resultado.sync] sale de los metadatos de Firestore: si el documento tiene escrituras locales que
 * todavía no confirmó el servidor (por ejemplo, se registró sin conexión) queda PENDIENTE.
 */
internal fun DocumentSnapshot.aResultado(): Resultado? {
    if (!exists()) return null
    return try {
        Resultado(
            trabajoId = getString("trabajoId") ?: id,
            inspectorId = getString("inspectorId") ?: return invalido("inspectorId"),
            veredicto = getString("veredicto")?.let { v -> Veredicto.entries.find { it.name == v } }
                ?: return invalido("veredicto"),
            observaciones = getString("observaciones").orEmpty(),
            fecha = getTimestamp("fecha")?.toInstant() ?: return invalido("fecha"),
            sync = if (metadata.hasPendingWrites()) SyncEstado.PENDIENTE else SyncEstado.SINCRONIZADO,
            fotos = (get("fotos") as? List<*>)
                ?.filterIsInstance<String>()
                ?.map { url -> Foto(rutaLocal = null, urlRemota = url, subida = true) }
                .orEmpty()
        )
    } catch (e: RuntimeException) {
        Log.w(Firestore.TAG, "Resultado ${reference.path} con datos inválidos; se ignora", e)
        null
    }
}

private fun DocumentSnapshot.invalido(campo: String): Nothing? {
    Log.w(Firestore.TAG, "Documento ${reference.path} sin el campo obligatorio '$campo'; se ignora")
    return null
}
