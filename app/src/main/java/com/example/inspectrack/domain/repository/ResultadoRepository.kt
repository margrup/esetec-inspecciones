package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Resultado
import kotlinx.coroutines.flow.Flow

interface ResultadoRepository {
    fun observarPorPit(nroPit: String): Flow<Resultado?>
    fun observarPorTrabajo(trabajoId: String): Flow<Resultado?>
    suspend fun registrar(resultado: Resultado)
}
