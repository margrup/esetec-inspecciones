package com.example.inspectrack.data.fotos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log
import com.example.inspectrack.domain.model.Foto
import com.example.inspectrack.domain.repository.FotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Guarda las fotos en el almacenamiento interno de la app (no en la galería: otras apps no las ven).
 *
 * - Temporales de la cámara: cache/camara/ (se borran apenas se comprimen).
 * - Pendientes de subir:    files/fotos/{trabajoId}/{nombre}.jpg (se borran recién cuando
 *   la subida a Storage quedó confirmada en Firestore, ver [SubidorFotos]).
 */
class AlmacenLocalFotos(context: Context) : FotoRepository {

    private val appContext = context.applicationContext

    /** Carpeta de temporales de la cámara. Tiene que coincidir con res/xml/file_paths.xml. */
    private val carpetaCamara get() = File(appContext.cacheDir, "camara").apply { mkdirs() }

    private val carpetaFotos get() = File(appContext.filesDir, "fotos")

    /** Archivo local de una foto pendiente. Lo usa también el Worker para encontrarla. */
    fun archivo(trabajoId: String, nombre: String): File =
        File(File(carpetaFotos, trabajoId), "$nombre.jpg")

    override fun crearArchivoParaCamara(): String =
        File.createTempFile("camara_", ".jpg", carpetaCamara).absolutePath

    override suspend fun guardarComprimida(rutaCamara: String, trabajoId: String): Foto =
        withContext(Dispatchers.IO) {
            val origen = File(rutaCamara)
            // El nombre empieza con la hora para que las fotos queden en el orden en que se sacaron.
            val nombre = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val destino = archivo(trabajoId, nombre)
            try {
                destino.parentFile?.mkdirs()
                destino.writeBytes(comprimir(origen))
            } finally {
                origen.delete()
            }
            Foto(nombre = nombre, rutaLocal = destino.absolutePath, urlRemota = null)
        }

    override fun descartarArchivoCamara(rutaCamara: String) {
        File(rutaCamara).delete()
    }

    override fun descartar(foto: Foto) {
        val ruta = foto.rutaLocal ?: return
        if (!File(ruta).delete()) Log.w(TAG, "No se pudo borrar la foto local $ruta")
    }

    /**
     * Devuelve el JPEG de [origen] en a lo sumo [MAX_BYTES]: primero lo achica a [LADO_MAXIMO] px,
     * después baja la calidad y, si con eso no alcanza, sigue achicando la imagen.
     */
    private fun comprimir(origen: File): ByteArray {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(origen.path, limites)
        require(limites.outWidth > 0 && limites.outHeight > 0) { "La cámara no devolvió una foto válida" }

        // Lectura submuestreada: evita cargar en memoria la foto completa de 12+ megapíxeles.
        var muestreo = 1
        while (max(limites.outWidth, limites.outHeight) / (muestreo * 2) >= LADO_MAXIMO) muestreo *= 2
        val leida = BitmapFactory.decodeFile(origen.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
            ?: error("No se pudo leer la foto de la cámara")

        var imagen = enderezarYEscalar(leida, gradosExif(origen), LADO_MAXIMO)
        try {
            while (true) {
                for (calidad in CALIDADES) {
                    val bytes = ByteArrayOutputStream().use { salida ->
                        imagen.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
                        salida.toByteArray()
                    }
                    if (bytes.size <= MAX_BYTES) return bytes
                }
                imagen = enderezarYEscalar(imagen, 0, (max(imagen.width, imagen.height) * 0.75f).roundToInt())
            }
        } finally {
            imagen.recycle()
        }
    }

    /** Muchas cámaras guardan la foto "acostada" y marcan la rotación en el EXIF; acá se aplica. */
    private fun gradosExif(archivo: File): Int = try {
        when (ExifInterface(archivo.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (e: Exception) {
        0
    }

    /** Rota [grados] y deja el lado mayor en [ladoMaximo] px como mucho. Recicla [bitmap] si crea uno nuevo. */
    private fun enderezarYEscalar(bitmap: Bitmap, grados: Int, ladoMaximo: Int): Bitmap {
        val escala = minOf(1f, ladoMaximo.toFloat() / max(bitmap.width, bitmap.height))
        if (grados == 0 && escala == 1f) return bitmap
        val matriz = Matrix().apply {
            postScale(escala, escala)
            postRotate(grados.toFloat())
        }
        val resultado = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
        if (resultado !== bitmap) bitmap.recycle()
        return resultado
    }

    companion object {
        private const val TAG = "InspecTrackFotos"

        /** Tamaño máximo de cada foto. storage.rules usa el mismo límite. */
        const val MAX_BYTES = 400 * 1024

        private const val LADO_MAXIMO = 1600
        private val CALIDADES = listOf(85, 70, 55, 40)
    }
}
