package com.example.inspectrack.domain.model

import java.time.Instant
import java.time.temporal.ChronoUnit

fun Trabajo.urgencia(ahora: Instant): Urgencia = when {
    vencimiento.isBefore(ahora) -> Urgencia.VENCIDO
    vencimiento.isBefore(ahora.plus(48, ChronoUnit.HOURS)) -> Urgencia.VENCE_PRONTO
    else -> Urgencia.EN_PLAZO
}

fun puedeConfirmar(veredicto: Veredicto?, observaciones: String): Boolean = when (veredicto) {
    null -> false
    Veredicto.RECHAZADO -> observaciones.isNotBlank()
    Veredicto.APROBADO -> true
}
