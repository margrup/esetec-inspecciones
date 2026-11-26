package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.first

/** Lo que el usuario guardó en el celular y todavía no llegó al servidor. */
data class SinEnviar(
    val cantidad: Int,
    /** true: entregas de dibujo (dibujante). false: inspecciones (inspector). */
    val sonEntregasDeDibujo: Boolean = false
) {
    companion object {
        val NADA = SinEnviar(0)
    }
}

/**
 * Cosas del usuario logueado que todavía no llegaron al servidor: inspecciones registradas (el
 * inspector) o entregas de dibujo (el dibujante). Se usa antes de cerrar sesión: si hay alguna, se
 * pide confirmación, porque sin sesión no se envían.
 */
class ContarInspeccionesSinEnviarUseCase(
    private val authRepository: AuthRepository,
    private val resultadoRepository: ResultadoRepository,
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(): SinEnviar {
        val usuario = authRepository.usuarioActual.first() ?: return SinEnviar.NADA
        return when (usuario.rol) {
            Rol.INSPECTOR -> SinEnviar(resultadoRepository.contarSinEnviar(usuario.id))
            Rol.DIBUJANTE -> SinEnviar(
                trabajoRepository.contarEntregasSinEnviar(usuario.id),
                sonEntregasDeDibujo = true
            )
            // Como hasta ahora, para el supervisor no se cuenta nada (no registra inspecciones).
            Rol.SUPERVISOR -> SinEnviar.NADA
        }
    }
}
