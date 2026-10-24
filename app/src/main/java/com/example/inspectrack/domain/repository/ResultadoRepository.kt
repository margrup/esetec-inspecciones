package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Resultado
import kotlinx.coroutines.flow.Flow

interface ResultadoRepository {
    fun observar(trabajoId: String): Flow<Resultado?>
    suspend fun obtener(trabajoId: String): Resultado?
    suspend fun registrar(resultado: Resultado)
}
