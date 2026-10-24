package com.example.inspectrack.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuedeConfirmarTest {

    @Test
    fun puedeConfirmar_rechazoSinObservacion_devuelveFalse() {
        val resultado = puedeConfirmar(Veredicto.RECHAZADO, "")
        assertFalse(resultado)
    }

    @Test
    fun puedeConfirmar_rechazoConObservacion_devuelveTrue() {
        val resultado = puedeConfirmar(Veredicto.RECHAZADO, "Gabinete en mal estado")
        assertTrue(resultado)
    }

    @Test
    fun puedeConfirmar_aprobadoSinObservacion_devuelveTrue() {
        val resultado = puedeConfirmar(Veredicto.APROBADO, "")
        assertTrue(resultado)
    }

    @Test
    fun puedeConfirmar_veredictoNull_devuelveFalse() {
        val resultado = puedeConfirmar(null, "Cualquier observación")
        assertFalse(resultado)
    }
}
