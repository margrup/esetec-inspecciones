package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Trabajo
import kotlinx.coroutines.flow.Flow

interface TrabajoRepository {
    fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>>
    fun observarTodos(): Flow<List<Trabajo>>
    suspend fun obtener(id: String): Trabajo?
    suspend fun obtenerPorPit(nroPit: String): Trabajo?
    suspend fun guardar(trabajo: Trabajo)

    /**
     * Da permiso de solo lectura al [inspectorId] sobre el trabajo con PIT [nroPitOrigen], para que
     * vea el historial de ese PIT aunque lo haya inspeccionado otra persona. Lo llama el supervisor
     * al asignar un trabajo con pitOrigen. Sin reglas de acceso (Fakes) no hace falta: no hace nada.
     */
    suspend fun permitirLecturaHistorial(nroPitOrigen: String, inspectorId: String) {}
}
