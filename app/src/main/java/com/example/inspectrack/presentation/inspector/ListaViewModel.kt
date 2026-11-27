package com.example.inspectrack.presentation.inspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.usecase.ObtenerTrabajosCompletadosUseCase
import com.example.inspectrack.domain.usecase.ObtenerTrabajosPriorizadosUseCase
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.errorDeCarga
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Tarjeta de la Lista. [resultado] solo se usa en la pestaña "Completados". */
data class ItemLista(
    val trabajo: Trabajo,
    val resultado: Resultado? = null
)

class ListaViewModel(
    private val obtenerTrabajosPriorizadosUseCase: ObtenerTrabajosPriorizadosUseCase,
    private val obtenerTrabajosCompletadosUseCase: ObtenerTrabajosCompletadosUseCase,
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<ItemLista>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<ItemLista>>> = _uiState.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _tabSeleccionada = MutableStateFlow(0) // 0: Pendientes, 1: Completados
    val tabSeleccionada: StateFlow<Int> = _tabSeleccionada.asStateFlow()

    private val _cantidadPendientes = MutableStateFlow(0)
    val cantidadPendientes: StateFlow<Int> = _cantidadPendientes.asStateFlow()

    private val _ultimaActualizacion = MutableStateFlow<String?>(null)
    val ultimaActualizacion: StateFlow<String?> = _ultimaActualizacion.asStateFlow()

    private var inspectorIdActual: String = "insp1"
    private var esPrimerIngreso: Boolean = true
    private var cargaJob: Job? = null

    init {
        observarUsuarioYConectividad()
    }

    fun seleccionarTab(index: Int) {
        _tabSeleccionada.value = index
        cargarTrabajos()
    }

    fun reintentar() {
        _uiState.value = UiState.Loading
        cargarTrabajos()
    }

    private fun observarUsuarioYConectividad() {
        authRepository.usuarioActual
            .onEach { usuario ->
                if (usuario != null) {
                    inspectorIdActual = usuario.id
                }
            }.launchIn(viewModelScope)

        combine(
            conectividadRepository.enLinea,
            tabSeleccionada
        ) { enLinea, _ ->
            _sinConexion.value = !enLinea
            cargarTrabajos()
        }.launchIn(viewModelScope)
    }

    fun cargarTrabajos() {
        val enLinea = !sinConexion.value

        // Cancela la escucha anterior: con Firestore cada recolección abre un snapshot listener,
        // y sin esto se acumulaba uno nuevo en cada cambio de pestaña o de conectividad.
        cargaJob?.cancel()
        // Pendientes y completados salen de casos de uso distintos: el de pendientes descarta los
        // completados (también lo usa el Mapa), así que no sirve para la pestaña "Completados".
        // Firestore comparte un solo listener para las dos consultas, porque son la misma.
        cargaJob = combine(
            obtenerTrabajosPriorizadosUseCase(inspectorIdActual),
            obtenerTrabajosCompletadosUseCase(inspectorIdActual)
        ) { pendientes, completados -> pendientes to completados }
            .onEach { (pendientes, completados) ->
                _cantidadPendientes.value = pendientes.size

                val listaFiltrada = if (_tabSeleccionada.value == 0) {
                    pendientes.map { ItemLista(trabajo = it) }
                } else {
                    completados.map { ItemLista(trabajo = it.trabajo, resultado = it.resultado) }
                }
                val sinNingunTrabajo = pendientes.isEmpty() && completados.isEmpty()

                if (!enLinea && sinNingunTrabajo && esPrimerIngreso) {
                    _uiState.value = UiState.Error(
                        mensaje = "Necesitás conexión a Internet para cargar tus asignaciones por primera vez.",
                        tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION
                    )
                } else if (listaFiltrada.isEmpty()) {
                    _uiState.value = UiState.Empty
                    if (enLinea && _ultimaActualizacion.value == null) {
                        _ultimaActualizacion.value = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                    }
                    esPrimerIngreso = false
                } else {
                    _uiState.value = UiState.Content(listaFiltrada)
                    if (enLinea && _ultimaActualizacion.value == null) {
                        _ultimaActualizacion.value = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                    }
                    esPrimerIngreso = false
                }
            }
            // Error de Firestore (por ejemplo, lectura rechazada): pantalla de error con "Reintentar".
            .catch { e -> _uiState.value = errorDeCarga(e, "No se pudieron cargar tus trabajos.") }
            .launchIn(viewModelScope)
    }
}
