package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import kotlinx.coroutines.flow.first

/**
 * Inspecciones del usuario logueado que todavía no llegaron al servidor. Se usa antes de cerrar
 * sesión: si hay alguna, se pide confirmación, porque sin sesión no se envían.
 */
class ContarInspeccionesSinEnviarUseCase(
    private val authRepository: AuthRepository,
    private val resultadoRepository: ResultadoRepository
) {
    suspend operator fun invoke(): Int {
        val usuario = authRepository.usuarioActual.first() ?: return 0
        return resultadoRepository.contarSinEnviar(usuario.id)
    }
}
