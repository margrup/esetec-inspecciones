package com.example.inspectrack.data.segen

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.segen.SegenReader
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.temporal.ChronoUnit

class FakeSegenReader : SegenReader {

    override suspend fun leer(archivo: ByteArray): SegenLeido {
        delay(1500) // Simula lectura de archivo de 1,5s
        return SegenLeido(
            id = "segen_import_001",
            nroPit = "2600037890",
            pitOrigen = null,
            servicio = "Acometida Industrial",
            tipoPedido = "Medición Especial",
            direccion = "Av. Santa Fe 3200",
            entreCalles = "Billinghurst y Coronel Díaz",
            partido = "CABA",
            cliente = "Fábrica de Insumos S.R.L.",
            nroCliente = "CLI-55443",
            telefonos = null, // Campo no leído
            representanteTecnico = "Ing. Mario Rossi",
            vencimiento = Instant.now().plus(3, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = null,
            latitud = -34.5880,
            longitud = -58.4100,
            camposNoLeidos = setOf("telefonos")
        )
    }
}
