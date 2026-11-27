package com.example.inspectrack.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrimerIngresoSinConexionTest {

    @Test
    fun `sin conexion y sin datos la primera vez pide conexion`() {
        val primerIngreso = PrimerIngresoSinConexion("mensaje")

        val error = primerIngreso.evaluar(enLinea = false, sinDatos = true)

        assertEquals(ErrorTipo.PRIMER_INGRESO_SIN_CONEXION, error?.tipo)
        assertEquals("mensaje", error?.mensaje)
    }

    @Test
    fun `con conexion o con datos no es primer ingreso`() {
        assertNull(PrimerIngresoSinConexion("m").evaluar(enLinea = true, sinDatos = true))
        assertNull(PrimerIngresoSinConexion("m").evaluar(enLinea = false, sinDatos = false))
    }

    @Test
    fun `una vez que se mostraron datos, quedarse sin nada offline ya no es primer ingreso`() {
        val primerIngreso = PrimerIngresoSinConexion("m")
        primerIngreso.evaluar(enLinea = false, sinDatos = false)

        assertNull(primerIngreso.evaluar(enLinea = false, sinDatos = true))
    }

    @Test
    fun `al volver la conexion deja de pedirla`() {
        val primerIngreso = PrimerIngresoSinConexion("m")
        primerIngreso.evaluar(enLinea = false, sinDatos = true)

        assertNull(primerIngreso.evaluar(enLinea = true, sinDatos = true))
        assertNull(primerIngreso.evaluar(enLinea = false, sinDatos = true))
    }
}
