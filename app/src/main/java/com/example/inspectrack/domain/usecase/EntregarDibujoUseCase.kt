package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import java.time.Instant

/** ¿El link al CAD es válido? Tiene que ser https:// y tener algo después. */
fun cadUrlValida(cadUrl: String): Boolean {
    val url = cadUrl.trim()
    return url.startsWith("https://") && url.length > "https://".length && url.none { it.isWhitespace() }
}

/**
 * El dibujante marca el dibujo como entregado: el trabajo pasa a DIBUJO_ENTREGADO con el link al
 * archivo CAD, una observación opcional y la fecha. Se escribe sin esperar al servidor.
 */
class EntregarDibujoUseCase(
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(
        trabajoId: String,
        dibujanteId: String,
        cadUrl: String,
        observacion: String,
        fecha: Instant = Instant.now()
    ): Result<Unit> {
        if (!cadUrlValida(cadUrl)) {
            return Result.failure(IllegalArgumentException("El link al archivo CAD tiene que empezar con https://"))
        }
        val trabajo = trabajoRepository.obtener(trabajoId)
            ?: return Result.failure(IllegalStateException("No se encontró el trabajo."))
        if (trabajo.dibujanteId != dibujanteId) {
            return Result.failure(IllegalStateException("Este trabajo no está derivado a vos."))
        }
        if (trabajo.estado != EstadoTrabajo.EN_DIBUJO) {
            return Result.failure(IllegalStateException("Este dibujo ya fue entregado."))
        }

        trabajoRepository.entregarDibujo(
            trabajoId = trabajoId,
            cadUrl = cadUrl.trim(),
            observacion = observacion.trim().ifBlank { null },
            fecha = fecha
        )
        return Result.success(Unit)
    }
}
