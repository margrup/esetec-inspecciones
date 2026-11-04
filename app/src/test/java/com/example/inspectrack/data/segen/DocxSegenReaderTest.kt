package com.example.inspectrack.data.segen

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DocxSegenReaderTest {

    @Test
    fun leer_segenEjemplo1_leeTodosLosCamposIncluyendoDireccionNroClienteYTelefono() = runTest {
        val file = File("src/main/assets/segen_ejemplo.docx")
        assertTrue("El archivo segen_ejemplo.docx debe existir", file.exists())

        val bytes = file.readBytes()
        val reader = DocxSegenReader()
        val leido = reader.leer(bytes)

        assertEquals("2600037890", leido.nroPit)
        assertEquals("2600034871", leido.pitOrigen)
        assertEquals("Acometida Industrial", leido.servicio)
        assertEquals("Medición Especial", leido.tipoPedido)
        assertEquals("Av. Santa Fe 3200", leido.direccion)
        assertEquals("Billinghurst y Coronel Díaz", leido.entreCalles)
        assertEquals("CABA", leido.partido)
        assertEquals("Fábrica de Insumos S.R.L.", leido.cliente)
        assertEquals("CLI-55443", leido.nroCliente)
        assertEquals(listOf("1144556677"), leido.telefonos)
        assertEquals("Ing. Mario Rossi", leido.representanteTecnico)
        assertTrue("No debe haber campos no leídos", leido.camposNoLeidos.isEmpty())
    }

    @Test
    fun leer_segenEjemplo2_leeTodosLosCampos() = runTest {
        val file = File("src/main/assets/segen_ejemplo_2.docx")
        assertTrue("El archivo segen_ejemplo_2.docx debe existir", file.exists())

        val bytes = file.readBytes()
        val reader = DocxSegenReader()
        val leido = reader.leer(bytes)

        assertEquals("2600099888", leido.nroPit)
        assertEquals("2600035871", leido.pitOrigen)
        assertEquals("Medición Trifásica Industriales", leido.servicio)
        assertEquals("Inspección de Puesta a Tierra", leido.tipoPedido)
        assertEquals("Av. Corrientes 1450", leido.direccion)
        assertEquals("Uruguay y Talcahuano", leido.entreCalles)
        assertEquals("CABA", leido.partido)
        assertEquals("Distribuidora Norte S.A.", leido.cliente)
        assertEquals("CLI-99887", leido.nroCliente)
        assertEquals(listOf("1133445566"), leido.telefonos)
        assertEquals("Ing. Laura Benítez", leido.representanteTecnico)
        assertTrue("No debe haber campos no leídos", leido.camposNoLeidos.isEmpty())
    }
}
