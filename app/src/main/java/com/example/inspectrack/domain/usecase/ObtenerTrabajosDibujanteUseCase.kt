package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObtenerTrabajosDibujanteUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    fun pendientes(dibujanteId: String): Flow<List<Trabajo>> {
        return trabajoRepository.observarTodos().map { trabajos ->
            trabajos.filter { it.dibujanteId == dibujanteId && it.estado == EstadoTrabajo.ASIGNADO_DIBUJANTE }
        }
    }

    fun completados(dibujanteId: String): Flow<List<Trabajo>> {
        return trabajoRepository.observarTodos().map { trabajos ->
            trabajos.filter { it.dibujanteId == dibujanteId && it.estado != EstadoTrabajo.ASIGNADO_DIBUJANTE && it.estado != EstadoTrabajo.PENDIENTE && it.estado != EstadoTrabajo.REVISADO_INSPECTOR }
        }
    }
}
