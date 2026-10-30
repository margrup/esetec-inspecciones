package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository

class AsignarTrabajoUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(trabajo: Trabajo, inspectorId: String) {
        val trabajoActualizado = trabajo.copy(inspectorId = inspectorId)
        trabajoRepository.guardar(trabajoActualizado)
    }
}
