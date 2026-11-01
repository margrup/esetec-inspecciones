package com.example.inspectrack.domain.model

/**
 * Foto de evidencia de un resultado.
 *
 * @param nombre identificador de la foto dentro del resultado (sin extensión). Es el nombre del
 *   archivo en Storage: resultados/{trabajoId}/{nombre}.jpg.
 * @param rutaLocal archivo comprimido en el almacenamiento interno, mientras no se haya subido.
 * @param urlRemota URL de descarga en Storage; null mientras la foto está pendiente de subir.
 */
data class Foto(
    val nombre: String,
    val rutaLocal: String?,
    val urlRemota: String?
) {
    val subida: Boolean get() = urlRemota != null
}
