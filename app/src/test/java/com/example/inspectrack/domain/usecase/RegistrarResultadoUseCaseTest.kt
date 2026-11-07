package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RegistrarResultadoUseCaseTest {

    private val fecha = Instant.parse("2025-03-01T10:00:00Z")

    private class FakeTrabajoRepository(
        val trabajos: MutableMap<String, Trabajo> = mutableMapOf()
    ) : TrabajoRepository {
        override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> = flowOf(trabajos.values.toList())
        override fun observarTodos(): Flow<List<Trabajo>> = flowOf(trabajos.values.toList())
        override suspend fun obtener(id: String): Trabajo? = trabajos[id]
        override suspend fun obtenerPorPit(nroPit: String): Trabajo? = trabajos.values.find { it.nroPit == nroPit }
        override suspend fun guardar(trabajo: Trabajo) { trabajos[trabajo.id] = trabajo }
    }

    private class FakeResultadoRepository(
        val resultados: MutableList<Resultado> = mutableListOf()
    ) : ResultadoRepository {
        override fun observarPorPit(nroPit: String): Flow<Resultado?> = flowOf(resultados.find { it.trabajoId == nroPit })
        override fun observarPorTrabajo(trabajoId: String): Flow<Resultado?> = flowOf(resultados.find { it.trabajoId == trabajoId })
        override suspend fun registrar(resultado: Resultado) { resultados.add(resultado) }
        override suspend fun contarSinEnviar(inspectorId: String): Int = 0
    }

    private fun crearTrabajo(id: String) = Trabajo(
        id = id,
        nroPit = "PIT-$id",
        pitOrigen = null,
        servicio = "Servicio",
        tipoPedido = "Pedido",
        direccion = "Direccion",
        entreCalles = null,
        partido = null,
        cliente = null,
        nroCliente = null,
        telefonos = emptyList(),
        representanteTecnico = null,
        vencimiento = fecha,
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp1",
        dibujanteId = null,
        latitud = null,
        longitud = null
    )

    @Test
    fun invoke_rechazoSinObservacion_retornaFailure() = runTest {
        val trabajoRepo = FakeTrabajoRepository()
        val resultadoRepo = FakeResultadoRepository()
        val useCase = RegistrarResultadoUseCase(resultadoRepo, trabajoRepo)

        val res = useCase("1", "insp1", Veredicto.RECHAZADO, "")

        assertTrue(res.isFailure)
        assertTrue(resultadoRepo.resultados.isEmpty())
    }

    @Test
    fun invoke_datosValidos_registraResultadoConSyncPendienteYCompletaTrabajo() = runTest {
        val trabajoRepo = FakeTrabajoRepository(mutableMapOf("1" to crearTrabajo("1")))
        val resultadoRepo = FakeResultadoRepository()
        val useCase = RegistrarResultadoUseCase(resultadoRepo, trabajoRepo)

        val res = useCase("1", "insp1", Veredicto.APROBADO, "Todo en regla", fecha = fecha)

        assertTrue(res.isSuccess)
        val resultado = res.getOrNull()!!
        assertEquals(SyncEstado.PENDIENTE, resultado.sync)
        assertEquals(1, resultadoRepo.resultados.size)

        // Verificamos que el trabajo pasó a COMPLETADO
        val trabajoGuardado = trabajoRepo.obtener("1")
        assertEquals(EstadoTrabajo.REVISADO_INSPECTOR, trabajoGuardado?.estado)
    }
}
