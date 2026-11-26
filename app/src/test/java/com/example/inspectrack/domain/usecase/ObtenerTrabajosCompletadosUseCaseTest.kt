package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class ObtenerTrabajosCompletadosUseCaseTest {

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

    private class FakeResultadoRepository(
        private val lista: List<Resultado>
    ) : ResultadoRepository {
        override fun observarPorPit(nroPit: String): Flow<Resultado?> = flowOf(null)
        override fun observarPorTrabajo(trabajoId: String): Flow<Resultado?> =
            flowOf(lista.find { it.trabajoId == trabajoId })
        override suspend fun registrar(resultado: Resultado) {}
        override suspend fun contarSinEnviar(inspectorId: String): Int = 0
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
        latitud = null,
        longitud = null
    )

    private fun crearResultado(trabajoId: String, fecha: Instant) = Resultado(
        trabajoId = trabajoId,
        inspectorId = "insp1",
        veredicto = Veredicto.APROBADO,
        observaciones = "",
        fecha = fecha,
        sync = SyncEstado.SINCRONIZADO,
        fotos = emptyList()
    )

    @Test
    fun invoke_devuelveSoloCompletadosDelInspectorOrdenadosPorFechaDeInspeccion() = runTest {
        // El de vencimiento más viejo se inspeccionó último: tiene que ir primero.
        val inspeccionadoAyer = crearTrabajo("ayer", ahora.minus(10, ChronoUnit.DAYS), EstadoTrabajo.COMPLETADO)
        val inspeccionadoHaceUnaSemana = crearTrabajo("semana", ahora.minus(1, ChronoUnit.DAYS), EstadoTrabajo.COMPLETADO)
        val sinResultado = crearTrabajo("sin_resultado", ahora, EstadoTrabajo.COMPLETADO)
        val pendiente = crearTrabajo("pendiente", ahora.plus(5, ChronoUnit.HOURS), EstadoTrabajo.PENDIENTE)
        val deOtro = crearTrabajo("otro", ahora, EstadoTrabajo.COMPLETADO, "insp2")

        val useCase = ObtenerTrabajosCompletadosUseCase(
            FakeTrabajoRepository(listOf(inspeccionadoHaceUnaSemana, pendiente, sinResultado, inspeccionadoAyer, deOtro)),
            FakeResultadoRepository(
                listOf(
                    crearResultado("ayer", ahora.minus(1, ChronoUnit.DAYS)),
                    crearResultado("semana", ahora.minus(7, ChronoUnit.DAYS))
                )
            )
        )

        val resultado = useCase("insp1").first()

        assertEquals(listOf("ayer", "semana", "sin_resultado"), resultado.map { it.trabajo.id })
        assertEquals("ayer", resultado[0].resultado?.trabajoId)
        assertNull(resultado[2].resultado)
    }

    @Test
    fun invoke_trabajosDerivadosADibujo_siguenEnCompletadosDelInspector() = runTest {
        val enDibujo = crearTrabajo("en_dibujo", ahora, EstadoTrabajo.EN_DIBUJO)
        val entregado = crearTrabajo("entregado", ahora, EstadoTrabajo.DIBUJO_ENTREGADO)
        val useCase = ObtenerTrabajosCompletadosUseCase(
            FakeTrabajoRepository(listOf(enDibujo, entregado)),
            FakeResultadoRepository(
                listOf(
                    crearResultado("en_dibujo", ahora.minus(1, ChronoUnit.DAYS)),
                    crearResultado("entregado", ahora.minus(2, ChronoUnit.DAYS))
                )
            )
        )

        assertEquals(listOf("en_dibujo", "entregado"), useCase("insp1").first().map { it.trabajo.id })
    }

    @Test
    fun invoke_sinCompletados_devuelveListaVacia() = runTest {
        val useCase = ObtenerTrabajosCompletadosUseCase(
            FakeTrabajoRepository(listOf(crearTrabajo("p", ahora, EstadoTrabajo.PENDIENTE))),
            FakeResultadoRepository(emptyList())
        )

        assertTrue(useCase("insp1").first().isEmpty())
    }
}
