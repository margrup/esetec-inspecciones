package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Urgencia
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ObtenerTrabajosPriorizadosUseCaseTest {

    private val ahora = Instant.parse("2025-03-01T10:00:00Z")

    private class FakeTrabajoRepository(
        private val trabajos: List<Trabajo>
    ) : TrabajoRepository {
        override suspend fun getTrabajos(): List<Trabajo> = trabajos
        override suspend fun getTrabajoById(id: String): Trabajo? = trabajos.find { it.id == id }
    }

    @Test
    fun invoke_ordenaPorUrgenciaYVencimiento() = runBlocking {
        val tNormalLejano = Trabajo(
            id = "normal",
            titulo = "Normal",
            descripcion = "",
            direccion = "",
            fechaVencimiento = ahora.plus(Duration.ofHours(100))
        )
        val tVencidoAntiguo = Trabajo(
            id = "vencido_antiguo",
            titulo = "Vencido Antiguo",
            descripcion = "",
            direccion = "",
            fechaVencimiento = ahora.minus(Duration.ofHours(24))
        )
        val tProximo48h = Trabajo(
            id = "proximo_48h",
            titulo = "Próximo 48h",
            descripcion = "",
            direccion = "",
            fechaVencimiento = ahora.plus(Duration.ofHours(12))
        )
        val tVencidoReciente = Trabajo(
            id = "vencido_reciente",
            titulo = "Vencido Reciente",
            descripcion = "",
            direccion = "",
            fechaVencimiento = ahora.minus(Duration.ofHours(2))
        )

        // Lista desordenada
        val repository = FakeTrabajoRepository(
            listOf(tNormalLejano, tVencidoAntiguo, tProximo48h, tVencidoReciente)
        )
        val useCase = ObtenerTrabajosPriorizadosUseCase(repository)

        val resultado = useCase(ahora)

        // Verificamos el orden de priorización:
        // 1. Vencido antiguo (-24h)
        // 2. Vencido reciente (-2h)
        // 3. Próximo 48h (+12h)
        // 4. Normal (+100h)
        assertEquals(4, resultado.size)
        assertEquals("vencido_antiguo", resultado[0].id)
        assertEquals("vencido_reciente", resultado[1].id)
        assertEquals("proximo_48h", resultado[2].id)
        assertEquals("normal", resultado[3].id)

        // Verificamos las urgencias asociadas
        assertEquals(Urgencia.VENCIDO, resultado[0].calcularUrgencia(ahora))
        assertEquals(Urgencia.VENCIDO, resultado[1].calcularUrgencia(ahora))
        assertEquals(Urgencia.PROXIMO_48H, resultado[2].calcularUrgencia(ahora))
        assertEquals(Urgencia.NORMAL, resultado[3].calcularUrgencia(ahora))
    }
}
