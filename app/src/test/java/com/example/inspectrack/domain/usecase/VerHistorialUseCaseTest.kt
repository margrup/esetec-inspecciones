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
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class VerHistorialUseCaseTest {

    private val fecha = Instant.parse("2025-03-01T10:00:00Z")

    private class FakeTrabajoRepository(
        private val trabajos: List<Trabajo>
    ) : TrabajoRepository {
        override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> = flowOf(trabajos)
        override fun observarTodos(): Flow<List<Trabajo>> = flowOf(trabajos)
        override suspend fun obtener(id: String): Trabajo? = trabajos.find { it.id == id }
        override suspend fun obtenerPorPit(nroPit: String): Trabajo? = trabajos.find { it.nroPit == nroPit }
        override suspend fun guardar(trabajo: Trabajo) {}
    }

    private class FakeResultadoRepository(
        private val resultados: Map<String, Resultado>
    ) : ResultadoRepository {
        override fun observarPorPit(nroPit: String): Flow<Resultado?> = flowOf(resultados.values.find { it.trabajoId == nroPit })
        override fun observarPorTrabajo(trabajoId: String): Flow<Resultado?> = flowOf(resultados[trabajoId])
        override suspend fun registrar(resultado: Resultado) {}
        override suspend fun contarSinEnviar(inspectorId: String): Int = 0
    }

    private fun crearTrabajo(id: String, nroPit: String, pitOrigen: String?) = Trabajo(
        id = id,
        nroPit = nroPit,
        pitOrigen = pitOrigen,
        servicio = "Svc",
        tipoPedido = "Tipo",
        direccion = "Dir",
        entreCalles = null,
        partido = null,
        cliente = null,
        nroCliente = null,
        telefonos = emptyList(),
        representanteTecnico = null,
        vencimiento = fecha,
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp",
        latitud = null,
        longitud = null
    )

    @Test
    fun invoke_sinPitOrigen_devuelveNull() = runTest {
        val trabajoActual = crearTrabajo("2", "PIT-200", pitOrigen = null)
        val trabajoRepo = FakeTrabajoRepository(listOf(trabajoActual))
        val resultadoRepo = FakeResultadoRepository(emptyMap())

        val useCase = VerHistorialUseCase(trabajoRepo, resultadoRepo)
        val resultado = useCase(trabajoActual)

        assertNull(resultado)
    }

    @Test
    fun invoke_conPitOrigenValido_devuelveResultadoAnterior() = runTest {
        val trabajoAnterior = crearTrabajo("1", "PIT-100", pitOrigen = null)
        val trabajoActual = crearTrabajo("2", "PIT-200", pitOrigen = "PIT-100")

        val resultadoAnterior = Resultado(
            trabajoId = "1",
            inspectorId = "insp",
            veredicto = Veredicto.RECHAZADO,
            observaciones = "Falta térmica de protección",
            fecha = fecha,
            sync = SyncEstado.SINCRONIZADO,
            fotos = emptyList()
        )

        val trabajoRepo = FakeTrabajoRepository(listOf(trabajoAnterior, trabajoActual))
        val resultadoRepo = FakeResultadoRepository(mapOf("1" to resultadoAnterior))

        val useCase = VerHistorialUseCase(trabajoRepo, resultadoRepo)
        val resultado = useCase(trabajoActual)

        assertEquals(resultadoAnterior, resultado)
    }
}
