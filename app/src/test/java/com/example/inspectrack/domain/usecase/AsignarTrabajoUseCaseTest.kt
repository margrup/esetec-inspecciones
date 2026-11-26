package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class AsignarTrabajoUseCaseTest {

    private class FakeTrabajoRepository : TrabajoRepository {
        var trabajoGuardado: Trabajo? = null

        override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> = flowOf(emptyList())
        override fun observarTodos(): Flow<List<Trabajo>> = flowOf(emptyList())
        override suspend fun obtener(id: String): Trabajo? = trabajoGuardado
        override suspend fun obtenerPorPit(nroPit: String): Trabajo? = null
        override suspend fun guardar(trabajo: Trabajo) {
            trabajoGuardado = trabajo
        }

        val lecturasHistorial = mutableListOf<Pair<String, String>>()
        override suspend fun permitirLecturaHistorial(nroPitOrigen: String, inspectorId: String) {
            lecturasHistorial += nroPitOrigen to inspectorId
        }
    }

    @Test
    fun invoke_asignaInspectorYGuardaTrabajo() = runTest {
        val repo = FakeTrabajoRepository()
        val useCase = AsignarTrabajoUseCase(repo)

        useCase(trabajoSinAsignar, "insp_nuevo")

        assertEquals("insp_nuevo", repo.trabajoGuardado?.inspectorId)
        assertEquals(emptyList<Pair<String, String>>(), repo.lecturasHistorial)
    }

    @Test
    fun invoke_conPitOrigen_habilitaLecturaDelHistorialAlInspector() = runTest {
        val repo = FakeTrabajoRepository()
        val useCase = AsignarTrabajoUseCase(repo)

        useCase(trabajoSinAsignar.copy(pitOrigen = "PIT-0"), "insp_nuevo")

        assertEquals(listOf("PIT-0" to "insp_nuevo"), repo.lecturasHistorial)
    }

    private val trabajoSinAsignar = Trabajo(
        id = "t1",
        nroPit = "PIT-1",
        pitOrigen = null,
        servicio = "Svc",
        tipoPedido = "Tipo",
        direccion = "Dir",
        entreCalles = null,
        partido = null,
        cliente = null,
        nroCliente = null,
        telefonos = emptyList(),
        representanteTecnico = null,
        vencimiento = Instant.now(),
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = null,
        latitud = null,
        longitud = null
    )
}
