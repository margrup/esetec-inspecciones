package com.example.inspectrack.domain.model

import java.time.Duration
import java.time.Instant

enum class EstadoTrabajo {
    PENDIENTE,
    EN_PROCESO,
    COMPLETADO,
    CANCELADO
}

enum class Urgencia {
    VENCIDO,
    PROXIMO_48H,
    NORMAL
}

data class Trabajo(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val direccion: String,
    val fechaVencimiento: Instant,
    val estado: EstadoTrabajo = EstadoTrabajo.PENDIENTE,
    val inspectorId: String? = null,
    val zona: String = ""
) {
    fun calcularUrgencia(fechaActual: Instant = Instant.now()): Urgencia {
        return when {
            fechaVencimiento.isBefore(fechaActual) -> Urgencia.VENCIDO
            !fechaVencimiento.isAfter(fechaActual.plus(Duration.ofHours(48))) -> Urgencia.PROXIMO_48H
            else -> Urgencia.NORMAL
        }
    }
}
