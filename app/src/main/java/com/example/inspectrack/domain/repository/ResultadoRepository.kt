package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Resultado
import kotlinx.coroutines.flow.Flow

interface ResultadoRepository {
    fun observarPorPit(nroPit: String): Flow<Resultado?>
    fun observarPorTrabajo(trabajoId: String): Flow<Resultado?>
    suspend fun registrar(resultado: Resultado)

    /**
     * Cuántos resultados del inspector guardados en este celular todavía no llegaron al servidor
     * (el resultado sin confirmar o alguna foto sin subir). Solo mira lo local: no necesita conexión.
     */
    suspend fun contarSinEnviar(inspectorId: String): Int
}
