package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObtenerTrabajosPriorizadosUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> {
        return trabajoRepository.observarDelInspector(inspectorId).map { priorizarTrabajos(it) }
    }

    fun observarTodos(): Flow<List<Trabajo>> {
        return trabajoRepository.observarTodos().map { priorizarTrabajos(it) }
    }

    fun priorizarTrabajos(trabajos: List<Trabajo>): List<Trabajo> {
        val (completados, pendientes) = trabajos.partition { it.estado == EstadoTrabajo.COMPLETADO }
        return pendientes.sortedBy { it.vencimiento } + completados.sortedBy { it.vencimiento }
    }
}
