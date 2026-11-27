package com.example.inspectrack.presentation.components

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class TextosTrabajoTest {

    private fun trabajo(servicio: String, tipoPedido: String) = Trabajo(
        id = "1",
        nroPit = "123",
        pitOrigen = null,
        servicio = servicio,
        tipoPedido = tipoPedido,
        direccion = "Calle 1",
        entreCalles = null,
        partido = null,
        cliente = null,
        nroCliente = null,
        telefonos = emptyList(),
        representanteTecnico = null,
        vencimiento = Instant.EPOCH,
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = null,
        latitud = null,
        longitud = null
    )

    @Test
    fun `con servicio muestra PIT y servicio`() {
        assertEquals("PIT 123 · Medidor", lineaPitServicio(trabajo("Medidor", "Alta")))
        assertEquals("PIT 123 · Medidor (Alta)", lineaPitServicio(trabajo("Medidor", "Alta"), conTipoPedido = true))
    }

    @Test
    fun `sin servicio no deja el separador colgando`() {
        assertEquals("PIT 123", lineaPitServicio(trabajo("", "")))
        assertEquals("PIT 123", lineaPitServicio(trabajo("  ", ""), conTipoPedido = true))
        assertEquals("PIT 123 · Alta", lineaPitServicio(trabajo("", "Alta"), conTipoPedido = true))
    }

    @Test
    fun `unirConPunto omite partes vacias`() {
        assertEquals("Panel", unirConPunto("Panel", ""))
        assertEquals("Panel · Capital", unirConPunto("Panel", "Capital"))
        assertEquals("a · b", unirConPunto(null, "a", " ", "b"))
    }
}
