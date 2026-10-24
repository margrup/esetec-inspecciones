package com.example.inspectrack.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class TrabajoUrgenciaTest {

    private val ahora = Instant.parse("2025-03-01T10:00:00Z")

    @Test
    fun calcularUrgencia_cuandoVencido_devuelveVencido() {
        val trabajo = Trabajo(
            id = "1",
            titulo = "Inspección de Transformador",
            descripcion = "Mantenimiento preventivo",
            direccion = "Av. Corrientes 123",
            fechaVencimiento = ahora.minus(Duration.ofHours(5))
        )

        val urgencia = trabajo.calcularUrgencia(ahora)

        assertEquals(Urgencia.VENCIDO, urgencia)
    }

    @Test
    fun calcularUrgencia_cuandoVenceEnProximas48Horas_devuelveProximo48h() {
        val trabajo = Trabajo(
            id = "2",
            titulo = "Verificación de Subestación",
            descripcion = "Revisión de tableros",
            direccion = "Calle San Martín 456",
            fechaVencimiento = ahora.plus(Duration.ofHours(24))
        )

        val urgencia = trabajo.calcularUrgencia(ahora)

        assertEquals(Urgencia.PROXIMO_48H, urgencia)
    }

    @Test
    fun calcularUrgencia_cuandoVenceEnExactamente48Horas_devuelveProximo48h() {
        val trabajo = Trabajo(
            id = "3",
            titulo = "Control de Cables",
            descripcion = "Medición de tensión",
            direccion = "Ruta 9 Km 50",
            fechaVencimiento = ahora.plus(Duration.ofHours(48))
        )

        val urgencia = trabajo.calcularUrgencia(ahora)

        assertEquals(Urgencia.PROXIMO_48H, urgencia)
    }

    @Test
    fun calcularUrgencia_cuandoVenceDespuesDe48Horas_devuelveNormal() {
        val trabajo = Trabajo(
            id = "4",
            titulo = "Inspección General",
            descripcion = "Rutina semestral",
            direccion = "Belgrano 789",
            fechaVencimiento = ahora.plus(Duration.ofHours(72))
        )

        val urgencia = trabajo.calcularUrgencia(ahora)

        assertEquals(Urgencia.NORMAL, urgencia)
    }
}
