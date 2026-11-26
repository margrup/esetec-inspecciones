package com.example.inspectrack.presentation.supervisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.AsignarTrabajoUseCase
import com.example.inspectrack.domain.usecase.ImportarSegenUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class PasoImportacion {
    SELECCIONAR_ARCHIVO,
    LEYENDO,
    REVISAR_DATOS,
    EXACTO_ASIGNADO,
    ERROR_ARCHIVO_INVALIDO
}

class ImportarViewModel(
    private val importarSegenUseCase: ImportarSegenUseCase,
    private val asignarTrabajoUseCase: AsignarTrabajoUseCase,
    private val trabajoRepository: TrabajoRepository,
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _step = MutableStateFlow(PasoImportacion.SELECCIONAR_ARCHIVO)
    val step: StateFlow<PasoImportacion> = _step.asStateFlow()

    private val _segenLeido = MutableStateFlow<SegenLeido?>(null)
    val segenLeido: StateFlow<SegenLeido?> = _segenLeido.asStateFlow()

    private val _inspectorSeleccionado = MutableStateFlow<String?>(null)
    val inspectorSeleccionado: StateFlow<String?> = _inspectorSeleccionado.asStateFlow()

    private val _listaInspectores = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val listaInspectores: StateFlow<List<Pair<String, String>>> = _listaInspectores.asStateFlow()

    private val _trabajoAsignado = MutableStateFlow<Trabajo?>(null)
    val trabajoAsignado: StateFlow<Trabajo?> = _trabajoAsignado.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    val campoTelefonoCompletado = MutableStateFlow("")

    init {
        conectividadRepository.enLinea
            .onEach { enLinea ->
                _sinConexion.value = !enLinea
            }.launchIn(viewModelScope)

        authRepository.observarInspectores()
            .onEach { inspectores ->
                val lista = inspectores.map { it.id to it.nombre }
                _listaInspectores.value = lista
                if (_inspectorSeleccionado.value == null || lista.none { it.first == _inspectorSeleccionado.value }) {
                    _inspectorSeleccionado.value = lista.firstOrNull()?.first
                }
            }.launchIn(viewModelScope)
    }

    fun procesarArchivo(bytes: ByteArray) {
        viewModelScope.launch {
            _step.value = PasoImportacion.LEYENDO
            try {
                if (bytes.isEmpty()) {
                    _step.value = PasoImportacion.ERROR_ARCHIVO_INVALIDO
                    return@launch
                }
                val leido = importarSegenUseCase(bytes)
                _segenLeido.value = leido
                _step.value = PasoImportacion.REVISAR_DATOS
            } catch (e: Exception) {
                _step.value = PasoImportacion.ERROR_ARCHIVO_INVALIDO
            }
        }
    }

    fun seleccionarInspector(id: String) {
        _inspectorSeleccionado.value = id
    }

    fun asignarTrabajo() {
        val leido = _segenLeido.value ?: return
        val inspectorId = _inspectorSeleccionado.value ?: return

        val telefonosFinales = if (!leido.telefonos.isNullOrEmpty()) {
            leido.telefonos
        } else if (campoTelefonoCompletado.value.isNotBlank()) {
            listOf(campoTelefonoCompletado.value)
        } else {
            emptyList()
        }

        val trabajo = Trabajo(
            id = leido.id ?: "segen_${System.currentTimeMillis()}",
            nroPit = leido.nroPit ?: "2600037890",
            pitOrigen = leido.pitOrigen,
            servicio = leido.servicio ?: "Servicio General",
            tipoPedido = leido.tipoPedido ?: "Inspección",
            direccion = leido.direccion ?: "Dirección sin especificar",
            entreCalles = leido.entreCalles,
            partido = leido.partido ?: "CABA",
            cliente = leido.cliente ?: "Cliente no informado",
            nroCliente = leido.nroCliente ?: "-",
            telefonos = telefonosFinales,
            representanteTecnico = leido.representanteTecnico,
            vencimiento = leido.vencimiento ?: Instant.now().plus(3, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = inspectorId,
            // Sin respaldo fijo: si la dirección no se pudo ubicar, el trabajo queda sin marcador en el mapa.
            latitud = leido.latitud,
            longitud = leido.longitud
        )

        viewModelScope.launch {
            asignarTrabajoUseCase(trabajo, inspectorId)
            _trabajoAsignado.value = trabajo
            _step.value = PasoImportacion.EXACTO_ASIGNADO
        }
    }

    fun importarOtro() {
        _segenLeido.value = null
        _trabajoAsignado.value = null
        campoTelefonoCompletado.value = ""
        _step.value = PasoImportacion.SELECCIONAR_ARCHIVO
    }

    fun cargarAMano() {
        val dummyLeido = SegenLeido(
            id = "segen_manual_${System.currentTimeMillis()}",
            nroPit = "2600039999",
            servicio = "Inspección de Obra",
            tipoPedido = "General",
            direccion = "Av. Corrientes 1000",
            partido = "CABA",
            cliente = "Consorcio Central",
            vencimiento = Instant.now().plus(2, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE
        )
        viewModelScope.launch {
            _step.value = PasoImportacion.LEYENDO
            _segenLeido.value = importarSegenUseCase.ubicar(dummyLeido)
            _step.value = PasoImportacion.REVISAR_DATOS
        }
    }
}
