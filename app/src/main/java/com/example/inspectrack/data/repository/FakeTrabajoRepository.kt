package com.example.inspectrack.data.repository

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.temporal.ChronoUnit

class FakeTrabajoRepository : TrabajoRepository {

    private val ahora = Instant.now()

    private val trabajosIniciales = listOf(
        // 1. VENCIDO
        Trabajo(
            id = "1",
            nroPit = "2600035871",
            pitOrigen = null,
            servicio = "Electricidad",
            tipoPedido = "Acometida",
            direccion = "Av. Rivadavia 6120",
            entreCalles = "Carabobo y Puan",
            partido = "CABA",
            cliente = "Carlos Rodríguez",
            nroCliente = "CLI-10203",
            telefonos = listOf("1144556677"),
            representanteTecnico = "Ing. Rossi",
            vencimiento = ahora.minus(2, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = -34.6245,
            longitud = -58.4521
        ),
        // 2. Vence hoy a las 23:59 (con pitOrigen 2600034871)
        Trabajo(
            id = "2",
            nroPit = "2600035902",
            pitOrigen = "2600034871",
            servicio = "Gabinete de Medición",
            tipoPedido = "Re-inspección",
            direccion = "Alberdi 1450",
            entreCalles = "Pueyrredón y Picheuta",
            partido = "CABA",
            cliente = "Empresa S.A.",
            nroCliente = "CLI-40506",
            telefonos = listOf("1133221100"),
            representanteTecnico = "Tec. Fernández",
            vencimiento = ahora.plus(5, ChronoUnit.HOURS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = -34.6288,
            longitud = -58.4412
        ),
        // 3. Vence mañana
        Trabajo(
            id = "3",
            nroPit = "2600036011",
            pitOrigen = null,
            servicio = "Puesta a Tierra",
            tipoPedido = "Inspección Periódica",
            direccion = "Rosario 845",
            entreCalles = "Centenera y Guayaquil",
            partido = "CABA",
            cliente = "María González",
            nroCliente = "CLI-70809",
            telefonos = listOf("1155667788"),
            representanteTecnico = null,
            vencimiento = ahora.plus(1, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = -34.6190,
            longitud = -58.4380
        ),
        // 4. Vence a 6 días
        Trabajo(
            id = "4",
            nroPit = "2600036150",
            pitOrigen = null,
            servicio = "Caja Principal de Protección",
            tipoPedido = "Alta de Servicio",
            direccion = "Directorio 2210",
            entreCalles = "Rivera Indarte y Membrillar",
            partido = "CABA",
            cliente = "Consorcio Edificio Directorio",
            nroCliente = "CLI-90102",
            telefonos = listOf("1166778899"),
            representanteTecnico = "Ing. López",
            vencimiento = ahora.plus(6, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = -34.6321,
            longitud = -58.4610
        ),
        // 5. Completado 1
        Trabajo(
            id = "5",
            nroPit = "2600034871",
            pitOrigen = null,
            servicio = "Medidor Trifásico",
            tipoPedido = "Inspección Inicial",
            direccion = "Alberdi 1450",
            entreCalles = "Pueyrredón y Picheuta",
            partido = "CABA",
            cliente = "Empresa S.A.",
            nroCliente = "CLI-40506",
            telefonos = listOf("1133221100"),
            representanteTecnico = "Tec. Fernández",
            vencimiento = ahora.minus(10, ChronoUnit.DAYS),
            estado = EstadoTrabajo.COMPLETADO,
            inspectorId = "insp1",
            latitud = -34.6288,
            longitud = -58.4412
        ),
        // 6. Completado 2
        Trabajo(
            id = "6",
            nroPit = "2600033100",
            pitOrigen = null,
            servicio = "Caja de Conexión Subterránea",
            tipoPedido = "Mantenimiento",
            direccion = "Av. Carabobo 520",
            entreCalles = "Rivadavia y Alberdi",
            partido = "CABA",
            cliente = "Pedro Martínez",
            nroCliente = "CLI-11223",
            telefonos = listOf("1122112211"),
            representanteTecnico = null,
            vencimiento = ahora.minus(15, ChronoUnit.DAYS),
            estado = EstadoTrabajo.COMPLETADO,
            inspectorId = "insp1",
            latitud = -34.6260,
            longitud = -58.4550
        )
    )

    private val trabajosFlow = MutableStateFlow(trabajosIniciales)

    override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> {
        return trabajosFlow.map { lista -> lista.filter { it.inspectorId == inspectorId } }
    }

    override fun observarTodos(): Flow<List<Trabajo>> {
        return trabajosFlow
    }

    override suspend fun obtener(id: String): Trabajo? {
        return trabajosFlow.value.find { it.id == id }
    }

    override suspend fun obtenerPorPit(nroPit: String): Trabajo? {
        return trabajosFlow.value.find { it.nroPit == nroPit }
    }

    override suspend fun guardar(trabajo: Trabajo) {
        trabajosFlow.update { lista ->
            val index = lista.indexOfFirst { it.id == trabajo.id }
            if (index >= 0) {
                lista.toMutableList().apply { set(index, trabajo) }
            } else {
                lista + trabajo
            }
        }
    }
}
