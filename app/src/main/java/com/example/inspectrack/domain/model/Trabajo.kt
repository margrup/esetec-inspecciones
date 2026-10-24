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
    val longitud: Double?
)
