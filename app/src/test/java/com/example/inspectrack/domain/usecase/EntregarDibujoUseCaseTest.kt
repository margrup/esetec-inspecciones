package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntregarDibujoUseCaseTest {

    private val fecha = FECHA_BASE.plusSeconds(7200)
    private val link = "https://drive.google.com/file/d/abc123/view"

    private fun enDibujo() = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.EN_DIBUJO, dibujanteId = "dib1"))

    @Test
    fun linkValido_pasaADibujoEntregadoConLinkObservacionYFecha() = runTest {
        val trabajos = enDibujo()

        val resultado = EntregarDibujoUseCase(trabajos)("t1", "dib1", "  $link  ", " Escala 1:50 ", fecha)

        assertTrue(resultado.isSuccess)
        val trabajo = trabajos.obtener("t1")!!
        assertEquals(EstadoTrabajo.DIBUJO_ENTREGADO, trabajo.estado)
        assertEquals(link, trabajo.cadUrl)
        assertEquals("Escala 1:50", trabajo.observacionDibujo)
        assertEquals(fecha, trabajo.fechaEntregaDibujo)
    }

    @Test
    fun observacionVacia_seGuardaComoNull() = runTest {
        val trabajos = enDibujo()

        EntregarDibujoUseCase(trabajos)("t1", "dib1", link, "   ", fecha)

        assertNull(trabajos.obtener("t1")!!.observacionDibujo)
    }

    @Test
    fun linkSinHttps_seRechazaYNoCambiaNada() = runTest {
        val trabajos = enDibujo()
        val useCase = EntregarDibujoUseCase(trabajos)

        listOf("http://servidor/plano.dwg", "drive.google.com/x", "https://", "https://con espacio", "").forEach { malo ->
            assertTrue("Debería rechazar '$malo'", useCase("t1", "dib1", malo, "", fecha).isFailure)
        }
        assertEquals(EstadoTrabajo.EN_DIBUJO, trabajos.obtener("t1")!!.estado)
        assertNull(trabajos.obtener("t1")!!.cadUrl)
    }

    @Test
    fun yaEntregado_noSeEntregaDeNuevo() = runTest {
        val trabajos = TrabajosEnMemoria(
            trabajoDeDibujo("t1", EstadoTrabajo.DIBUJO_ENTREGADO, dibujanteId = "dib1", fechaEntregaDibujo = FECHA_BASE)
        )

        assertTrue(EntregarDibujoUseCase(trabajos)("t1", "dib1", link, "", fecha).isFailure)
        assertEquals(FECHA_BASE, trabajos.obtener("t1")!!.fechaEntregaDibujo)
    }

    @Test
    fun trabajoDeOtroDibujante_seRechaza() = runTest {
        val trabajos = enDibujo()

        assertTrue(EntregarDibujoUseCase(trabajos)("t1", "dib2", link, "", fecha).isFailure)
        assertEquals(EstadoTrabajo.EN_DIBUJO, trabajos.obtener("t1")!!.estado)
    }

    @Test
    fun cadUrlValida_soloHttpsConContenido() {
        assertTrue(cadUrlValida(link))
        assertFalse(cadUrlValida("http://x.com"))
        assertFalse(cadUrlValida("https://"))
    }
}
