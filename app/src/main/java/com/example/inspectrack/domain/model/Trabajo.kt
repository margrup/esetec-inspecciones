package com.example.inspectrack.domain.model

import java.time.Instant

data class Trabajo(
    val id: String,
    val nroPit: String,
    val pitOrigen: String?,
    val servicio: String,
    val tipoPedido: String,
    val direccion: String,
    val entreCalles: String?,
    val partido: String?,
    val cliente: String?,
    val nroCliente: String?,
    val telefonos: List<String>,
    val representanteTecnico: String?,
    val vencimiento: Instant,
    val estado: EstadoTrabajo,
    val inspectorId: String?,
    val latitud: Double?,
    val longitud: Double?,

    // ---------- Dibujo (solo trabajos derivados por el supervisor) ----------
    val dibujanteId: String? = null,
    val dibujanteNombre: String? = null,
    val fechaDerivacion: Instant? = null,
    /** Link al archivo CAD que entrega el dibujante (https://...). */
    val cadUrl: String? = null,
    val observacionDibujo: String? = null,
    val fechaEntregaDibujo: Instant? = null
)
