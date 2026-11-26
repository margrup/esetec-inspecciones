package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.firstOrNull
import java.time.Instant

/**
 * El supervisor deriva a un dibujante una inspección COMPLETADA y APROBADA.
 * El trabajo pasa a EN_DIBUJO y guarda quién lo dibuja y cuándo se derivó.
 */
class DerivarADibujoUseCase(
    private val trabajoRepository: TrabajoRepository,
    private val resultadoRepository: ResultadoRepository
) {
    suspend operator fun invoke(
        trabajoId: String,
        dibujante: Usuario,
        fecha: Instant = Instant.now()
    ): Result<Unit> {
        if (dibujante.rol != Rol.DIBUJANTE) {
            return Result.failure(IllegalArgumentException("${dibujante.nombre} no es dibujante."))
        }
        val trabajo = trabajoRepository.obtener(trabajoId)
            ?: return Result.failure(IllegalStateException("No se encontró el trabajo."))
        if (trabajo.estado != EstadoTrabajo.COMPLETADO) {
            return Result.failure(IllegalStateException("Solo se pueden derivar trabajos completados que todavía no fueron derivados."))
        }
        val resultado = resultadoRepository.observarPorTrabajo(trabajoId).firstOrNull()
        if (resultado?.veredicto != Veredicto.APROBADO) {
            return Result.failure(IllegalStateException("Solo se pueden derivar a dibujo las inspecciones aprobadas."))
        }

        trabajoRepository.derivarADibujo(trabajoId, dibujante.id, dibujante.nombre, fecha)
        return Result.success(Unit)
    }
}
