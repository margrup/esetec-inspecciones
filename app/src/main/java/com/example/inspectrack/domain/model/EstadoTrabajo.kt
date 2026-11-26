package com.example.inspectrack.domain.model

/**
 * Ciclo de un trabajo:
 * PENDIENTE → (el inspector registra el resultado) → COMPLETADO
 *   → (el supervisor deriva una inspección aprobada) → EN_DIBUJO
 *   → (el dibujante entrega el link al CAD) → DIBUJO_ENTREGADO
 */
enum class EstadoTrabajo {
    PENDIENTE,
    COMPLETADO,
    EN_DIBUJO,
    DIBUJO_ENTREGADO
}

/**
 * Para el inspector, un trabajo derivado a dibujo sigue siendo una inspección completada:
 * aparece en "Completados" y ya no se puede registrar de nuevo.
 */
val EstadoTrabajo.inspeccionCompletada: Boolean
    get() = this != EstadoTrabajo.PENDIENTE
