package com.example.inspectrack.domain.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeocodificadorTest {

    @Test
    fun consulta_conPartidoDelConurbano() {
        assertEquals(
            "Av. Mitre 750, Avellaneda, Buenos Aires, Argentina",
            armarConsultaGeocodificacion("Av. Mitre 750", "Avellaneda")
        )
    }

    @Test
    fun consulta_cabaSeEscribeCompleto() {
        assertEquals(
            "Av. Corrientes 1450, Ciudad Autónoma de Buenos Aires, Buenos Aires, Argentina",
            armarConsultaGeocodificacion("Av. Corrientes 1450", "CABA")
        )
        assertEquals(
            "Alberdi 1450, Ciudad Autónoma de Buenos Aires, Buenos Aires, Argentina",
            armarConsultaGeocodificacion(" Alberdi 1450 ", "Capital Federal")
        )
    }

    @Test
    fun consulta_sinPartido() {
        assertEquals(
            "Rosario 845, Buenos Aires, Argentina",
            armarConsultaGeocodificacion("Rosario 845", null)
        )
        assertEquals(
            "Rosario 845, Buenos Aires, Argentina",
            armarConsultaGeocodificacion("Rosario 845", "  ")
        )
    }

    @Test
    fun areaAmba_contieneCabaYConurbano_peroNoOtrasCiudades() {
        assertTrue(AreaAmba.contiene(Coordenadas(-34.6037, -58.3816))) // Obelisco
        assertTrue(AreaAmba.contiene(Coordenadas(-34.6627, -58.3653))) // Avellaneda
        assertTrue(AreaAmba.contiene(Coordenadas(-34.9214, -57.9545))) // La Plata
        assertFalse(AreaAmba.contiene(Coordenadas(-32.9442, -60.6505))) // Rosario
        assertFalse(AreaAmba.contiene(Coordenadas(-38.0055, -57.5426))) // Mar del Plata
    }
}
