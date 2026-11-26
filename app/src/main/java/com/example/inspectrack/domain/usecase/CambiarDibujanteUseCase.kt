package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.repository.TrabajoRepository
import java.time.Instant

/**
 * El supervisor se equivocó de dibujante: pasa un trabajo EN_DIBUJO a otro dibujante. Sigue
 * EN_DIBUJO, con el dibujante nuevo y la fecha de derivación de ahora.
 */
class CambiarDibujanteUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(
        trabajoId: String,
        nuevoDibujante: Usuario,
        fecha: Instant = Instant.now()
    ): Result<Unit> {
        if (nuevoDibujante.rol != Rol.DIBUJANTE) {
            return Result.failure(IllegalArgumentException("${nuevoDibujante.nombre} no es dibujante."))
        }
        val trabajo = trabajoRepository.obtener(trabajoId)
            ?: return Result.failure(IllegalStateException("No se encontró el trabajo."))
        if (trabajo.estado != EstadoTrabajo.EN_DIBUJO) {
            return Result.failure(IllegalStateException("Solo se puede cambiar el dibujante de un trabajo en dibujo."))
        }
        if (trabajo.dibujanteId == nuevoDibujante.id) {
            return Result.failure(IllegalArgumentException("El trabajo ya está derivado a ${nuevoDibujante.nombre}."))
        }

        trabajoRepository.derivarADibujo(trabajoId, nuevoDibujante.id, nuevoDibujante.nombre, fecha)
        return Result.success(Unit)
    }
}
