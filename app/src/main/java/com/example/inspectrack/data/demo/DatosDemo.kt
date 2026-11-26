package com.example.inspectrack.data.demo

import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Datos de prueba compartidos por los repositorios Fake y por el botón "Cargar datos de demo"
 * que los sube a Firestore. Así los dos usan exactamente los mismos trabajos.
 *
 * Los vencimientos son relativos a [ahora], para que siempre haya uno vencido, uno que vence hoy, etc.
 */
object DatosDemo {

    /** PIT del trabajo completado cuyo resultado rechazado aparece como historial del trabajo 2. */
    const val PIT_CON_HISTORIAL = "2600034871"

    /**
     * @param inspectorHistorialId inspector del trabajo 5 (la visita anterior del PIT con historial).
     * Si es otro inspector, el trabajo 2 muestra un historial hecho por otra persona.
     */
    fun trabajos(
        ahora: Instant,
        inspectorId: String,
        prefijoId: String = "",
        inspectorHistorialId: String = inspectorId
    ): List<Trabajo> = listOf(
        // 1. VENCIDO
        Trabajo(
            id = "${prefijoId}1",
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
            inspectorId = inspectorId,
            latitud = -34.6245,
            longitud = -58.4521
        ),
        // 2. Vence hoy (con pitOrigen 2600034871 → muestra historial)
        Trabajo(
            id = "${prefijoId}2",
            nroPit = "2600035902",
            pitOrigen = PIT_CON_HISTORIAL,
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
            inspectorId = inspectorId,
            latitud = -34.6288,
            longitud = -58.4412
        ),
        // 3. Vence mañana
        Trabajo(
            id = "${prefijoId}3",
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
            inspectorId = inspectorId,
            latitud = -34.6190,
            longitud = -58.4380
        ),
        // 4. Vence a 6 días
        Trabajo(
            id = "${prefijoId}4",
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
            inspectorId = inspectorId,
            latitud = -34.6321,
            longitud = -58.4610
        ),
        // 5. Completado (PIT 2600034871, con resultado RECHAZADO)
        Trabajo(
            id = "${prefijoId}5",
            nroPit = PIT_CON_HISTORIAL,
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
            inspectorId = inspectorHistorialId,
            latitud = -34.6288,
            longitud = -58.4412
        ),
        // 6. Completado
        Trabajo(
            id = "${prefijoId}6",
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
            inspectorId = inspectorId,
            latitud = -34.6260,
            longitud = -58.4550
        )
    )

    /** Resultados de demo (incluye el rechazado del trabajo 5 e inspección aprobada de Carabobo 520). */
    fun resultados(
        ahora: Instant,
        inspectorId: String,
        prefijoId: String = "",
        inspectorHistorialId: String = inspectorId,
        inspectorHistorialNombre: String? = null
    ): List<Resultado> = listOf(
        resultadoRechazado(ahora, inspectorHistorialId, prefijoId, inspectorHistorialNombre),
        Resultado(
            trabajoId = "${prefijoId}6",
            inspectorId = inspectorId,
            veredicto = Veredicto.APROBADO,
            observaciones = "Inspección de caja subterránea aprobada. Parámetros de aislación y conexión conformes.",
            fecha = ahora,
            sync = SyncEstado.SINCRONIZADO,
            fotos = emptyList()
        )
    )

    /** Resultado rechazado del trabajo 5 (PIT 2600034871), que es el historial del trabajo 2. */
    fun resultadoRechazado(
        ahora: Instant,
        inspectorId: String,
        prefijoId: String = "",
        inspectorNombre: String? = null
    ): Resultado = Resultado(
        trabajoId = "${prefijoId}5",
        inspectorId = inspectorId,
        veredicto = Veredicto.RECHAZADO,
        observaciones = "Falta tapa en caja de medidor y puesta a tierra sin certificar.",
        fecha = ahora.minus(10, ChronoUnit.DAYS),
        sync = SyncEstado.SINCRONIZADO,
        fotos = emptyList(),
        inspectorNombre = inspectorNombre
    )
}
