package com.example.inspectrack.domain.model

import java.time.Instant

data class SegenLeido(
    val id: String? = null,
    val nroPit: String? = null,
    val pitOrigen: String? = null,
    val servicio: String? = null,
    val tipoPedido: String? = null,
    val direccion: String? = null,
    val entreCalles: String? = null,
    val partido: String? = null,
    val cliente: String? = null,
    val nroCliente: String? = null,
    val telefonos: List<String>? = null,
    val representanteTecnico: String? = null,
    val vencimiento: Instant? = null,
    val estado: EstadoTrabajo? = null,
    val inspectorId: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val camposNoLeidos: Set<String> = emptySet()
)
