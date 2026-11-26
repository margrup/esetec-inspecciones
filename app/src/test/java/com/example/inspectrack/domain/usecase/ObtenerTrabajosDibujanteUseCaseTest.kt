package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObtenerTrabajosDibujanteUseCaseTest {

    @Test
    fun separaParaDibujarYEntregados_soloLosDelDibujante_ordenados() = runTest {
        val trabajos = TrabajosEnMemoria(
            trabajoDeDibujo("vence-tarde", EstadoTrabajo.EN_DIBUJO, FECHA_BASE.plusSeconds(7200), dibujanteId = "dib1"),
            trabajoDeDibujo("vence-pronto", EstadoTrabajo.EN_DIBUJO, FECHA_BASE.plusSeconds(60), dibujanteId = "dib1"),
            trabajoDeDibujo("entregado-viejo", EstadoTrabajo.DIBUJO_ENTREGADO, dibujanteId = "dib1", fechaEntregaDibujo = FECHA_BASE),
            trabajoDeDibujo("entregado-nuevo", EstadoTrabajo.DIBUJO_ENTREGADO, dibujanteId = "dib1", fechaEntregaDibujo = FECHA_BASE.plusSeconds(600)),
            trabajoDeDibujo("de-otro", EstadoTrabajo.EN_DIBUJO, dibujanteId = "dib2"),
            trabajoDeDibujo("sin-derivar", EstadoTrabajo.COMPLETADO)
        )

        val resultado = ObtenerTrabajosDibujanteUseCase(trabajos)("dib1").first()

        assertEquals(listOf("vence-pronto", "vence-tarde"), resultado.paraDibujar.map { it.id })
        assertEquals(listOf("entregado-nuevo", "entregado-viejo"), resultado.entregados.map { it.id })
    }
}
