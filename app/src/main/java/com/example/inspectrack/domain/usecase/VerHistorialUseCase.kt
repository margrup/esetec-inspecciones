package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.firstOrNull

class VerHistorialUseCase(
    private val trabajoRepository: TrabajoRepository,
    private val resultadoRepository: ResultadoRepository
) {
    suspend operator fun invoke(trabajo: Trabajo): Resultado? {
        val pitOrigen = trabajo.pitOrigen ?: return null
        val trabajoAnterior = trabajoRepository.obtenerPorPit(pitOrigen) ?: return null
        return resultadoRepository.observarPorTrabajo(trabajoAnterior.id).firstOrNull()
    }
}
