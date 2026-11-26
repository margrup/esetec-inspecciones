package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.repository.TrabajoRepository

/**
 * El supervisor deshace una derivación: el trabajo EN_DIBUJO vuelve a COMPLETADO y se borran los
 * datos del dibujante. Un dibujo ya entregado no se puede cancelar.
 */
class CancelarDerivacionUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(trabajoId: String): Result<Unit> {
        val trabajo = trabajoRepository.obtener(trabajoId)
            ?: return Result.failure(IllegalStateException("No se encontró el trabajo."))
        if (trabajo.estado != EstadoTrabajo.EN_DIBUJO) {
            return Result.failure(IllegalStateException("Solo se puede cancelar la derivación de un trabajo en dibujo."))
        }

        trabajoRepository.cancelarDerivacion(trabajoId)
        return Result.success(Unit)
    }
}
