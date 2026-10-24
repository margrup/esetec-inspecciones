package com.example.inspectrack.domain.model

import java.time.Instant

data class Foto(
    val id: String,
    val url: String,
    val descripcion: String? = null,
    val fechaCaptura: Instant = Instant.now()
)
