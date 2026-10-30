package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.segen.SegenReader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportarSegenUseCaseTest {

    private class FakeSegenReader(
        private val resultado: SegenLeido
    ) : SegenReader {
        override suspend fun leer(archivo: ByteArray): SegenLeido = resultado
    }

    @Test
    fun invoke_usaSegenReaderYDevuelveSegenLeido() = runTest {
        val esperado = SegenLeido(
            id = "1",
            nroPit = "PIT-100",
            servicio = "Gas",
            camposNoLeidos = setOf("telefonos")
        )

        val reader = FakeSegenReader(esperado)
        val useCase = ImportarSegenUseCase(reader)

        val resultado = useCase("contenido_dummy".toByteArray())

        assertEquals(esperado, resultado)
    }
}
