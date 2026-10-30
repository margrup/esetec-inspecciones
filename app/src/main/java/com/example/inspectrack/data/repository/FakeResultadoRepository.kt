package com.example.inspectrack.data.repository

import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.temporal.ChronoUnit

class FakeResultadoRepository(
    private val trabajoRepository: TrabajoRepository? = null
) : ResultadoRepository {

    private val resultadosIniciales = listOf(
        Resultado(
            trabajoId = "5", // Trabajo con nroPit == "2600034871"
            inspectorId = "insp1",
            veredicto = Veredicto.RECHAZADO,
            observaciones = "Falta tapa en caja de medidor y puesta a tierra sin certificar.",
            fecha = Instant.now().minus(10, ChronoUnit.DAYS),
            sync = SyncEstado.SINCRONIZADO,
            fotos = emptyList()
        )
    )

    private val resultadosFlow = MutableStateFlow(resultadosIniciales)

    override fun observarPorPit(nroPit: String): Flow<Resultado?> {
        return resultadosFlow.map { lista ->
            val trabajo = trabajoRepository?.obtenerPorPit(nroPit)
            if (trabajo != null) {
                lista.find { it.trabajoId == trabajo.id }
            } else {
                if (nroPit == "2600034871") lista.find { it.trabajoId == "5" } else null
            }
        }
    }

    override fun observarPorTrabajo(trabajoId: String): Flow<Resultado?> {
        return resultadosFlow.map { lista -> lista.find { it.trabajoId == trabajoId } }
    }

    override suspend fun registrar(resultado: Resultado) {
        resultadosFlow.update { lista ->
            lista.filterNot { it.trabajoId == resultado.trabajoId } + resultado
        }
    }
}
