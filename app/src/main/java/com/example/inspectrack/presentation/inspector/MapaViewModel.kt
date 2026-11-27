package com.example.inspectrack.presentation.inspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.usecase.ObtenerTrabajosCompletadosUseCase
import com.example.inspectrack.domain.usecase.ObtenerTrabajosPriorizadosUseCase
import com.example.inspectrack.presentation.PrimerIngresoSinConexion
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.errorDeCarga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Datos que muestra el mapa.
 * @param trabajos pendientes que tienen coordenadas (se dibujan como marcadores).
 * @param sinUbicacion cantidad de pendientes que no tienen coordenadas y por eso no aparecen.
 */
data class MapaUiData(
    val trabajos: List<Trabajo>,
    val sinUbicacion: Int
)

class MapaViewModel(
    private val obtenerTrabajosPriorizadosUseCase: ObtenerTrabajosPriorizadosUseCase,
    private val obtenerTrabajosCompletadosUseCase: ObtenerTrabajosCompletadosUseCase,
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MapaUiData>>(UiState.Loading)
    val uiState: StateFlow<UiState<MapaUiData>> = _uiState.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _trabajoSeleccionado = MutableStateFlow<Trabajo?>(null)
    val trabajoSeleccionado: StateFlow<Trabajo?> = _trabajoSeleccionado.asStateFlow()

    private val primerIngreso = PrimerIngresoSinConexion(
        "Necesitás conexión a Internet para cargar tus asignaciones por primera vez."
    )
    private var cargaJob: Job? = null

    init {
        conectividadRepository.enLinea
            .onEach { enLinea -> _sinConexion.value = !enLinea }
            .launchIn(viewModelScope)
        cargarTrabajos()
    }

    fun seleccionarTrabajo(trabajo: Trabajo) {
        _trabajoSeleccionado.value = trabajo
    }

    fun deseleccionarTrabajo() {
        _trabajoSeleccionado.value = null
    }

    fun reintentar() {
        _uiState.value = UiState.Loading
        cargarTrabajos()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun cargarTrabajos() {
        cargaJob?.cancel()
        // Los completados solo se usan para saber si la caché tiene algo (primer ingreso sin conexión),
        // con el mismo criterio que la Lista: el mapa en sí muestra solo los pendientes.
        val trabajos = authRepository.usuarioActual
            .filterNotNull()
            .map { it.id }
            .distinctUntilChanged()
            .flatMapLatest { inspectorId ->
                combine(
                    obtenerTrabajosPriorizadosUseCase(inspectorId),
                    obtenerTrabajosCompletadosUseCase(inspectorId)
                ) { pendientes, completados -> pendientes to completados.isEmpty() }
            }
        cargaJob = combine(trabajos, conectividadRepository.enLinea) { datos, enLinea -> datos to enLinea }
            .onEach { (datos, enLinea) ->
                val (pendientes, sinCompletados) = datos
                val error = primerIngreso.evaluar(enLinea, sinDatos = pendientes.isEmpty() && sinCompletados)
                if (error != null) {
                    _uiState.value = error
                    return@onEach
                }
                val conUbicacion = pendientes.filter { it.latitud != null && it.longitud != null }
                _uiState.value = if (conUbicacion.isEmpty() && pendientes.isEmpty()) {
                    UiState.Empty
                } else {
                    UiState.Content(
                        MapaUiData(
                            trabajos = conUbicacion,
                            sinUbicacion = pendientes.size - conUbicacion.size
                        )
                    )
                }
                // Si el trabajo seleccionado ya no está pendiente (por ej. se registró), se cierra la tarjeta.
                val seleccionado = _trabajoSeleccionado.value
                if (seleccionado != null) {
                    _trabajoSeleccionado.value = conUbicacion.find { it.id == seleccionado.id }
                }
            }
            // Error de Firestore (por ejemplo, lectura rechazada): pantalla de error con "Reintentar".
            .catch { e -> _uiState.value = errorDeCarga(e, "No se pudieron cargar los trabajos del mapa.") }
            .launchIn(viewModelScope)
    }
}
