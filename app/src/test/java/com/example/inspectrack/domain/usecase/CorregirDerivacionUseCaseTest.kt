package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Cambiar dibujante" y "Cancelar derivación", para cuando el supervisor se equivocó. */
class CorregirDerivacionUseCaseTest {

    private val otroDibujante = Usuario(id = "dib2", nombre = "Marta Díaz", rol = Rol.DIBUJANTE, zona = Zona.CAPITAL)
    private val fecha = FECHA_BASE.plusSeconds(3600)

    private fun enDibujo() = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.EN_DIBUJO, dibujanteId = "dib1"))

    // ---------- Cambiar dibujante ----------

    @Test
    fun cambiarDibujante_enDibujo_quedaConElNuevoYFechaNueva() = runTest {
        val trabajos = enDibujo()

        val resultado = CambiarDibujanteUseCase(trabajos)("t1", otroDibujante, fecha)

        assertTrue(resultado.isSuccess)
        val trabajo = trabajos.obtener("t1")!!
        assertEquals(EstadoTrabajo.EN_DIBUJO, trabajo.estado)
        assertEquals("dib2", trabajo.dibujanteId)
        assertEquals("Marta Díaz", trabajo.dibujanteNombre)
        assertEquals(fecha, trabajo.fechaDerivacion)
    }

    @Test
    fun cambiarDibujante_alMismo_seRechaza() = runTest {
        val trabajos = enDibujo()
        val mismo = otroDibujante.copy(id = "dib1", nombre = "Carlos Ruiz")

        assertTrue(CambiarDibujanteUseCase(trabajos)("t1", mismo, fecha).isFailure)
        assertEquals(FECHA_BASE, trabajos.obtener("t1")!!.fechaDerivacion)
    }

    @Test
    fun cambiarDibujante_dibujoYaEntregado_seRechaza() = runTest {
        val trabajos = TrabajosEnMemoria(
            trabajoDeDibujo("t1", EstadoTrabajo.DIBUJO_ENTREGADO, dibujanteId = "dib1", fechaEntregaDibujo = FECHA_BASE)
        )

        assertTrue(CambiarDibujanteUseCase(trabajos)("t1", otroDibujante, fecha).isFailure)
        assertEquals("dib1", trabajos.obtener("t1")!!.dibujanteId)
    }

    @Test
    fun cambiarDibujante_aQuienNoEsDibujante_seRechaza() = runTest {
        val trabajos = enDibujo()

        assertTrue(CambiarDibujanteUseCase(trabajos)("t1", otroDibujante.copy(rol = Rol.INSPECTOR), fecha).isFailure)
        assertEquals("dib1", trabajos.obtener("t1")!!.dibujanteId)
    }

    // ---------- Cancelar derivación ----------

    @Test
    fun cancelarDerivacion_vuelveACompletadoYBorraLosDatosDelDibujante() = runTest {
        val trabajos = enDibujo()

        val resultado = CancelarDerivacionUseCase(trabajos)("t1")

        assertTrue(resultado.isSuccess)
        val trabajo = trabajos.obtener("t1")!!
        assertEquals(EstadoTrabajo.COMPLETADO, trabajo.estado)
        assertNull(trabajo.dibujanteId)
        assertNull(trabajo.dibujanteNombre)
        assertNull(trabajo.fechaDerivacion)
    }

    @Test
    fun cancelarDerivacion_dibujoYaEntregado_seRechaza() = runTest {
        val trabajos = TrabajosEnMemoria(
            trabajoDeDibujo("t1", EstadoTrabajo.DIBUJO_ENTREGADO, dibujanteId = "dib1", fechaEntregaDibujo = FECHA_BASE)
        )

        assertTrue(CancelarDerivacionUseCase(trabajos)("t1").isFailure)
        assertEquals(EstadoTrabajo.DIBUJO_ENTREGADO, trabajos.obtener("t1")!!.estado)
    }

    @Test
    fun cancelarDerivacion_trabajoSinDerivar_seRechaza() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.COMPLETADO))

        assertTrue(CancelarDerivacionUseCase(trabajos)("t1").isFailure)
    }
}
