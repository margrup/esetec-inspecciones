package com.example.inspectrack.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class UrgenciaTest {

    private val ahora = Instant.parse("2025-03-01T10:00:00Z")

    private fun crearTrabajoConVencimiento(vencimiento: Instant) = Trabajo(
        id = "1",
        nroPit = "PIT-001",
        pitOrigen = null,
        servicio = "Servicio de Luz",
        tipoPedido = "Inspección",
        direccion = "Av. Corrientes 123",
        entreCalles = "Florida y Maipú",
        partido = "Capital",
        cliente = "Juan Pérez",
        nroCliente = "C123",
        telefonos = listOf("1122334455"),
        representanteTecnico = "Tec. Gómez",
        vencimiento = vencimiento,
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp1",
        latitud = -34.6037,
        longitud = -58.3816
    )

    @Test
    fun urgencia_cuandoVencido_devuelveVencido() {
        val trabajo = crearTrabajoConVencimiento(ahora.minus(1, ChronoUnit.HOURS))
        assertEquals(Urgencia.VENCIDO, trabajo.urgencia(ahora))
    }

    @Test
    fun urgencia_cuandoVenceEn47Horas_devuelveVencePronto() {
        val trabajo = crearTrabajoConVencimiento(ahora.plus(47, ChronoUnit.HOURS))
        assertEquals(Urgencia.VENCE_PRONTO, trabajo.urgencia(ahora))
    }

    @Test
    fun urgencia_cuandoVenceEn49Horas_devuelveEnPlazo() {
        val trabajo = crearTrabajoConVencimiento(ahora.plus(49, ChronoUnit.HOURS))
        assertEquals(Urgencia.EN_PLAZO, trabajo.urgencia(ahora))
    }
}
