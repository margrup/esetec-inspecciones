package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class ObtenerTrabajosPriorizadosUseCaseTest {

    private val ahora = Instant.parse("2025-03-01T10:00:00Z")

    private class FakeTrabajoRepository(
        private val lista: List<Trabajo>
    ) : TrabajoRepository {
        override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> =
            flowOf(lista.filter { it.inspectorId == inspectorId })
        override fun observarTodos(): Flow<List<Trabajo>> = flowOf(lista)
        override suspend fun obtener(id: String): Trabajo? = lista.find { it.id == id }
        override suspend fun obtenerPorPit(nroPit: String): Trabajo? = lista.find { it.nroPit == nroPit }
        override suspend fun guardar(trabajo: Trabajo) {}
    }

    private fun crearTrabajo(id: String, vencimiento: Instant, estado: EstadoTrabajo, inspectorId: String = "insp1") = Trabajo(
        id = id,
        nroPit = "PIT-$id",
        pitOrigen = null,
        servicio = "Electricidad",
        tipoPedido = "Inspección",
        direccion = "Calle 123",
        entreCalles = null,
        partido = null,
        cliente = null,
        nroCliente = null,
        telefonos = emptyList(),
        representanteTecnico = null,
        vencimiento = vencimiento,
        estado = estado,
        inspectorId = inspectorId,
        dibujanteId = null,
        latitud = null,
        longitud = null
    )

    @Test
    fun invoke_devuelveSoloPendientesDelInspectorOrdenadosPorVencimientoAscendente() = runTest {
        val tPendienteLejano = crearTrabajo("p_lejano", ahora.plus(100, ChronoUnit.HOURS), EstadoTrabajo.PENDIENTE, "insp1")
        val tPendienteCercano = crearTrabajo("p_cercano", ahora.plus(10, ChronoUnit.HOURS), EstadoTrabajo.PENDIENTE, "insp1")
        val tCompletado = crearTrabajo("completado", ahora.plus(5, ChronoUnit.HOURS), EstadoTrabajo.COMPLETADO, "insp1")
        val tOtroInspector = crearTrabajo("otro", ahora.plus(1, ChronoUnit.HOURS), EstadoTrabajo.PENDIENTE, "insp2")

        val repo = FakeTrabajoRepository(listOf(tPendienteLejano, tCompletado, tPendienteCercano, tOtroInspector))
        val useCase = ObtenerTrabajosPriorizadosUseCase(repo)

        val resultado = useCase("insp1").first()

        assertEquals(2, resultado.size)
        assertEquals("p_cercano", resultado[0].id)   // Pendiente más cercano primero
        assertEquals("p_lejano", resultado[1].id)    // Pendiente más lejano segundo
    }
}
