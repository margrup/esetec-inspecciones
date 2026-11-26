package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Foto
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.model.puedeConfirmar
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import java.time.Instant

class RegistrarResultadoUseCase(
    private val resultadoRepository: ResultadoRepository,
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(
        trabajoId: String,
        inspectorId: String,
        veredicto: Veredicto?,
        observaciones: String,
        fotos: List<Foto> = emptyList(),
        fecha: Instant = Instant.now(),
        inspectorNombre: String? = null
    ): Result<Resultado> {
        if (!puedeConfirmar(veredicto, observaciones)) {
            return Result.failure(
                IllegalArgumentException("No se puede confirmar la inspección. Verifique el veredicto u observaciones introducidas.")
            )
        }

        val resultado = Resultado(
            trabajoId = trabajoId,
            inspectorId = inspectorId,
            veredicto = veredicto!!,
            observaciones = observaciones,
            fecha = fecha,
            sync = SyncEstado.PENDIENTE,
            fotos = fotos,
            inspectorNombre = inspectorNombre
        )

        resultadoRepository.registrar(resultado)

        val trabajoExistente = trabajoRepository.obtener(trabajoId)
        if (trabajoExistente != null) {
            trabajoRepository.guardar(trabajoExistente.copy(estado = EstadoTrabajo.COMPLETADO))
        }

        return Result.success(resultado)
    }
}
