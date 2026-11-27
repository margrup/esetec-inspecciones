package com.example.inspectrack.presentation.components

import com.example.inspectrack.domain.model.Trabajo

/** Une las partes que tienen texto con " · ", sin dejar separadores colgando por las vacías. */
fun unirConPunto(vararg partes: String?): String =
    partes.filterNot { it.isNullOrBlank() }.joinToString(" · ") { it!!.trim() }

/**
 * Línea de las tarjetas: "PIT 123 · Servicio" o, con [conTipoPedido], "PIT 123 · Servicio (Tipo)".
 * Si el trabajo no tiene servicio (o tipo de pedido) se omite, sin dejar "PIT 123 · ".
 */
fun lineaPitServicio(trabajo: Trabajo, conTipoPedido: Boolean = false): String {
    val servicio = trabajo.servicio.trim()
    val tipo = if (conTipoPedido) trabajo.tipoPedido.trim() else ""
    val detalle = when {
        servicio.isNotEmpty() && tipo.isNotEmpty() -> "$servicio ($tipo)"
        servicio.isNotEmpty() -> servicio
        else -> tipo
    }
    return unirConPunto("PIT ${trabajo.nroPit}", detalle)
}
