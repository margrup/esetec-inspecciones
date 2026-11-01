package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Foto

/** Fotos sacadas en Registrar, guardadas en el almacenamiento interno de la app hasta que se suben. */
interface FotoRepository {

    /** Ruta de un archivo temporal vacío donde la cámara puede escribir la foto original. */
    fun crearArchivoParaCamara(): String

    /**
     * Comprime la foto de [rutaCamara] (máximo 400 KB), la guarda como foto pendiente del trabajo
     * y borra el archivo temporal de la cámara.
     */
    suspend fun guardarComprimida(rutaCamara: String, trabajoId: String): Foto

    /** Borra el archivo temporal de la cámara (por ejemplo, si el inspector canceló la foto). */
    fun descartarArchivoCamara(rutaCamara: String)

    /** Borra una foto local que todavía no se envió (el inspector la quitó o salió sin confirmar). */
    fun descartar(foto: Foto)
}
