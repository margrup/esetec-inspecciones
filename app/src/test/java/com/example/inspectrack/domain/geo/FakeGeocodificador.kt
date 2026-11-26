package com.example.inspectrack.domain.geo

/** Geocodificador para tests: devuelve las coordenadas cargadas por dirección y registra las consultas. */
class FakeGeocodificador(
    private val porDireccion: Map<String, Coordenadas> = emptyMap()
) : Geocodificador {
    val consultas = mutableListOf<Pair<String, String?>>()

    override suspend fun geocodificar(direccion: String, partido: String?): Coordenadas? {
        consultas += direccion to partido
        return porDireccion[direccion]
    }
}
