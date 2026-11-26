package com.example.inspectrack.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TextoVencimientoTest {

    private val zona = ZoneId.of("America/Argentina/Buenos_Aires")

    // Miércoles 26/11/2026, 10:00 en Buenos Aires.
    private val ahora = Instant.parse("2026-11-26T13:00:00Z")

    private fun vence(isoUtc: String) = textoVencimiento(Instant.parse(isoUtc), ahora, zona)

    @Test
    fun venceHoy_muestraHoyYHora() {
        assertEquals("Vence hoy 11:48", vence("2026-11-26T14:48:00Z"))
    }

    @Test
    fun venceManana_muestraMananaYHora() {
        assertEquals("Vence mañana 11:48", vence("2026-11-27T14:48:00Z"))
    }

    @Test
    fun venceMasAdelante_muestraFechaYHora() {
        assertEquals("Vence: 02/12 11:48", vence("2026-12-02T14:48:00Z"))
    }

    @Test
    fun yaVencioOtroDia_muestraVencioConFechaYHora() {
        assertEquals("Venció: 24/11 11:48", vence("2026-11-24T14:48:00Z"))
    }

    @Test
    fun usaElDiaLocal_noElDeUtc() {
        // 26/11 23:30 en Buenos Aires ya es 27/11 en UTC: igual es "hoy".
        assertEquals("Vence hoy 23:30", vence("2026-11-27T02:30:00Z"))
    }
}
