package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.geo.Coordenadas
import com.example.inspectrack.domain.geo.FakeGeocodificador
import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.segen.SegenReader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportarSegenUseCaseTest {

    private class FakeSegenReader(
        private val resultado: SegenLeido
    ) : SegenReader {
        override suspend fun leer(archivo: ByteArray): SegenLeido = resultado
    }

    private val corrientes = Coordenadas(-34.6040, -58.3870)

    @Test
    fun invoke_usaSegenReaderYDevuelveSegenLeido() = runTest {
        val esperado = SegenLeido(
            id = "1",
            nroPit = "PIT-100",
            servicio = "Gas",
            camposNoLeidos = setOf("telefonos")
        )

        val useCase = ImportarSegenUseCase(FakeSegenReader(esperado), FakeGeocodificador())

        val resultado = useCase("contenido_dummy".toByteArray())

        assertEquals(esperado, resultado)
    }

    @Test
    fun invoke_geocodificaLaDireccionConSuPartido() = runTest {
        val leido = SegenLeido(id = "1", direccion = "Av. Corrientes 1450", partido = "CABA")
        val geo = FakeGeocodificador(mapOf("Av. Corrientes 1450" to corrientes))

        val resultado = ImportarSegenUseCase(FakeSegenReader(leido), geo)(ByteArray(1))

        assertEquals(corrientes.latitud, resultado.latitud!!, 0.0)
        assertEquals(corrientes.longitud, resultado.longitud!!, 0.0)
        assertEquals(listOf("Av. Corrientes 1450" to "CABA"), geo.consultas)
    }

    @Test
    fun invoke_direccionNoEncontrada_quedaSinCoordenadas_aunqueElReaderTraigaAlgunas() = runTest {
        // Las coordenadas salen solo de la dirección: nunca se conserva un valor fijo del reader.
        val leido = SegenLeido(id = "1", direccion = "Calle Inexistente 1", partido = "CABA", latitud = -34.588, longitud = -58.41)

        val resultado = ImportarSegenUseCase(FakeSegenReader(leido), FakeGeocodificador())(ByteArray(1))

        assertNull(resultado.latitud)
        assertNull(resultado.longitud)
    }

    @Test
    fun invoke_sinDireccion_noConsultaAlGeocodificador() = runTest {
        val geo = FakeGeocodificador(mapOf("" to corrientes))

        val resultado = ImportarSegenUseCase(FakeSegenReader(SegenLeido(id = "1", direccion = "  ")), geo)(ByteArray(1))

        assertNull(resultado.latitud)
        assertTrue(geo.consultas.isEmpty())
    }
}
