package com.example.inspectrack.domain.model

import java.time.Instant

data class Resultado(
    val trabajoId: String,
    val inspectorId: String,
    val veredicto: Veredicto,
    val observaciones: String,
    val fecha: Instant,
    val sync: SyncEstado,
    val fotos: List<Foto>,
    /** Nombre de quien hizo la inspección, guardado junto al resultado para mostrarlo en el historial. */
    val inspectorNombre: String? = null
)
