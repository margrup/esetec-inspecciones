package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.inspeccionCompletada
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Un trabajo completado junto con su resultado (null si todavía no se pudo leer). */
data class TrabajoCompletado(
    val trabajo: Trabajo,
    val resultado: Resultado?
)

/**
 * Trabajos completados del inspector con su resultado, de la inspección más reciente a la más vieja
 * (pestaña "Completados"). Escucha cada resultado en vivo, así el estado de sincronización se
 * actualiza solo cuando terminan de subir las fotos.
 */
class ObtenerTrabajosCompletadosUseCase(
    private val trabajoRepository: TrabajoRepository,
    private val resultadoRepository: ResultadoRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(inspectorId: String): Flow<List<TrabajoCompletado>> =
        trabajoRepository.observarDelInspector(inspectorId)
            .map { trabajos -> trabajos.filter { it.estado.inspeccionCompletada } }
            .flatMapLatest { completados ->
                if (completados.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(
                        completados.map { trabajo ->
                            resultadoRepository.observarPorTrabajo(trabajo.id)
                                .map { resultado -> TrabajoCompletado(trabajo, resultado) }
                        }
                    ) { items -> items.sortedWith(POR_FECHA_DE_INSPECCION) }
                }
            }

    private companion object {
        /** Más reciente primero; los que no tienen resultado van al final, por vencimiento. */
        val POR_FECHA_DE_INSPECCION = compareByDescending<TrabajoCompletado> { it.resultado?.fecha }
            .thenByDescending { it.trabajo.vencimiento }
    }
}
