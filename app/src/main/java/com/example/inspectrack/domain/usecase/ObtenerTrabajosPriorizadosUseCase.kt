package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import java.time.Instant

class ObtenerTrabajosPriorizadosUseCase(
    private val repository: TrabajoRepository
) {
    suspend operator fun invoke(fechaActual: Instant = Instant.now()): List<Trabajo> {
        return repository.getTrabajos()
            .sortedWith(
                compareBy<Trabajo> { it.calcularUrgencia(fechaActual) }
                    .thenBy { it.fechaVencimiento }
            )
    }
}
