package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.geo.Geocodificador
import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.segen.SegenReader

class ImportarSegenUseCase(
    private val segenReader: SegenReader,
    private val geocodificador: Geocodificador
) {
    /** Lee el SEGEN y le agrega las coordenadas de su dirección (null si no se pudo ubicar). */
    suspend operator fun invoke(archivo: ByteArray): SegenLeido = ubicar(segenReader.leer(archivo))

    /**
     * Geocodifica la dirección del SEGEN. Las coordenadas salen siempre de la dirección: si no se
     * encuentra, quedan en null (el trabajo se puede asignar igual, sin marcador en el mapa).
     */
    suspend fun ubicar(leido: SegenLeido): SegenLeido {
        val direccion = leido.direccion?.takeIf { it.isNotBlank() }
            ?: return leido.copy(latitud = null, longitud = null)
        val coordenadas = geocodificador.geocodificar(direccion, leido.partido)
        return leido.copy(latitud = coordenadas?.latitud, longitud = coordenadas?.longitud)
    }
}
