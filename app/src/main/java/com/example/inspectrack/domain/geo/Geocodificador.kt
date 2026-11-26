package com.example.inspectrack.domain.geo

/** Punto geográfico en grados decimales. */
data class Coordenadas(val latitud: Double, val longitud: Double)

/**
 * Convierte una dirección postal en coordenadas.
 *
 * Devuelve null si no encontró la dirección, si el resultado cae fuera del AMBA o si el servicio
 * no está disponible (sin conexión, sin Geocoder en el dispositivo, etc.). Nunca lanza excepciones.
 */
interface Geocodificador {
    suspend fun geocodificar(direccion: String, partido: String?): Coordenadas?
}

/** Rectángulo que contiene CABA y el conurbano (AMBA). Se usa para acotar y validar la búsqueda. */
object AreaAmba {
    const val LATITUD_SUR = -35.20
    const val LONGITUD_OESTE = -59.20
    const val LATITUD_NORTE = -34.20
    const val LONGITUD_ESTE = -57.90

    fun contiene(c: Coordenadas): Boolean =
        c.latitud in LATITUD_SUR..LATITUD_NORTE && c.longitud in LONGITUD_OESTE..LONGITUD_ESTE
}

private val ALIAS_CABA = setOf(
    "caba", "c.a.b.a.", "capital", "capital federal", "ciudad de buenos aires",
    "ciudad autonoma de buenos aires", "ciudad autónoma de buenos aires"
)

/**
 * Arma el texto de búsqueda: "calle altura, partido/localidad, Buenos Aires, Argentina".
 * "CABA" y sus variantes se escriben como "Ciudad Autónoma de Buenos Aires" para que el
 * geocodificador no lo confunda con la provincia.
 */
fun armarConsultaGeocodificacion(direccion: String, partido: String?): String {
    val partes = mutableListOf(direccion.trim())
    val partidoLimpio = partido?.trim().orEmpty()
    if (partidoLimpio.isNotEmpty()) {
        partes += if (partidoLimpio.lowercase() in ALIAS_CABA) {
            "Ciudad Autónoma de Buenos Aires"
        } else {
            partidoLimpio
        }
    }
    partes += "Buenos Aires"
    partes += "Argentina"
    return partes.joinToString(", ")
}
