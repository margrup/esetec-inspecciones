package com.example.inspectrack.domain.model

import java.time.Instant

data class Resultado(
    val id: String,
    val trabajoId: String,
    val observaciones: String,
    val aprobado: Boolean,
    val fotos: List<Foto> = emptyList(),
    val fechaRealizacion: Instant = Instant.now()
)
