package com.example.inspectrack.presentation.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val FORMATO_DIA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")

/**
 * Vencimiento con fecha y hora, como en la lista del inspector:
 * "Vence hoy 11:48", "Vence mañana 11:48", "Vence: 02/12 11:48" o, si ya pasó el día,
 * "Venció: 25/11 11:48".
 */
fun textoVencimiento(
    vencimiento: Instant,
    ahora: Instant = Instant.now(),
    zona: ZoneId = ZoneId.systemDefault()
): String {
    val fechaVencimiento = vencimiento.atZone(zona)
    val hoy = ahora.atZone(zona).toLocalDate()
    val dia = fechaVencimiento.toLocalDate()
    return when {
        dia == hoy -> "Vence hoy ${fechaVencimiento.format(FORMATO_HORA)}"
        dia == hoy.plusDays(1) -> "Vence mañana ${fechaVencimiento.format(FORMATO_HORA)}"
        dia.isBefore(hoy) -> "Venció: ${fechaVencimiento.format(FORMATO_DIA_HORA)}"
        else -> "Vence: ${fechaVencimiento.format(FORMATO_DIA_HORA)}"
    }
}
