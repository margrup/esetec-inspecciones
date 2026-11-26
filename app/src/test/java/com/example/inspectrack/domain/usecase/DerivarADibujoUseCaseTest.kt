package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.model.Zona
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DerivarADibujoUseCaseTest {

    private val dibujante = Usuario(id = "dib1", nombre = "Carlos Ruiz", rol = Rol.DIBUJANTE, zona = Zona.CAPITAL)
    private val fecha = FECHA_BASE.plusSeconds(3600)

    @Test
    fun aprobadoYCompletado_pasaAEnDibujoConDibujanteYFecha() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.COMPLETADO))
        val useCase = DerivarADibujoUseCase(trabajos, ResultadosEnMemoria(resultadoDe("t1", Veredicto.APROBADO)))

        val resultado = useCase("t1", dibujante, fecha)

        assertTrue(resultado.isSuccess)
        val trabajo = trabajos.obtener("t1")!!
        assertEquals(EstadoTrabajo.EN_DIBUJO, trabajo.estado)
        assertEquals("dib1", trabajo.dibujanteId)
        assertEquals("Carlos Ruiz", trabajo.dibujanteNombre)
        assertEquals(fecha, trabajo.fechaDerivacion)
    }

    @Test
    fun rechazado_noSePuedeDerivar() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.COMPLETADO))
        val useCase = DerivarADibujoUseCase(trabajos, ResultadosEnMemoria(resultadoDe("t1", Veredicto.RECHAZADO)))

        val resultado = useCase("t1", dibujante, fecha)

        assertTrue(resultado.isFailure)
        assertEquals(EstadoTrabajo.COMPLETADO, trabajos.obtener("t1")!!.estado)
        assertNull(trabajos.obtener("t1")!!.dibujanteId)
    }

    @Test
    fun sinResultado_noSePuedeDerivar() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.COMPLETADO))
        val useCase = DerivarADibujoUseCase(trabajos, ResultadosEnMemoria())

        assertTrue(useCase("t1", dibujante, fecha).isFailure)
        assertEquals(EstadoTrabajo.COMPLETADO, trabajos.obtener("t1")!!.estado)
    }

    @Test
    fun pendiente_noSePuedeDerivar() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.PENDIENTE))
        val useCase = DerivarADibujoUseCase(trabajos, ResultadosEnMemoria(resultadoDe("t1", Veredicto.APROBADO)))

        assertTrue(useCase("t1", dibujante, fecha).isFailure)
        assertEquals(EstadoTrabajo.PENDIENTE, trabajos.obtener("t1")!!.estado)
    }

    @Test
    fun yaDerivado_noSeDerivaDeNuevo() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.EN_DIBUJO, dibujanteId = "dib1"))
        val useCase = DerivarADibujoUseCase(trabajos, ResultadosEnMemoria(resultadoDe("t1", Veredicto.APROBADO)))
        val otro = dibujante.copy(id = "dib2", nombre = "Otra Persona")

        assertTrue(useCase("t1", otro, fecha).isFailure)
        assertEquals("dib1", trabajos.obtener("t1")!!.dibujanteId)
    }

    @Test
    fun usuarioQueNoEsDibujante_noSePuedeElegir() = runTest {
        val trabajos = TrabajosEnMemoria(trabajoDeDibujo("t1", EstadoTrabajo.COMPLETADO))
        val useCase = DerivarADibujoUseCase(trabajos, ResultadosEnMemoria(resultadoDe("t1", Veredicto.APROBADO)))
        val inspector = dibujante.copy(rol = Rol.INSPECTOR)

        assertTrue(useCase("t1", inspector, fecha).isFailure)
        assertEquals(EstadoTrabajo.COMPLETADO, trabajos.obtener("t1")!!.estado)
    }
}
