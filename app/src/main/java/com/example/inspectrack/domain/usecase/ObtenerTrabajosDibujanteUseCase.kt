package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class TrabajosDibujante(
    /** EN_DIBUJO, ordenados por vencimiento (el más urgente primero). */
    val paraDibujar: List<Trabajo>,
    /** DIBUJO_ENTREGADO, el último entregado primero. */
    val entregados: List<Trabajo>
)

class ObtenerTrabajosDibujanteUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    operator fun invoke(dibujanteId: String): Flow<TrabajosDibujante> =
        trabajoRepository.observarDelDibujante(dibujanteId).map { trabajos ->
            TrabajosDibujante(
                paraDibujar = trabajos
                    .filter { it.estado == EstadoTrabajo.EN_DIBUJO }
                    .sortedBy { it.vencimiento },
                entregados = trabajos
                    .filter { it.estado == EstadoTrabajo.DIBUJO_ENTREGADO }
                    .sortedByDescending { it.fechaEntregaDibujo }
            )
        }
}
