package com.example.inspectrack.presentation.inspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.usecase.ObtenerTrabajosPriorizadosUseCase
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.errorDeCarga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MapaUiData>>(UiState.Loading)
    val uiState: StateFlow<UiState<MapaUiData>> = _uiState.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _trabajoSeleccionado = MutableStateFlow<Trabajo?>(null)
    val trabajoSeleccionado: StateFlow<Trabajo?> = _trabajoSeleccionado.asStateFlow()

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
        cargaJob = authRepository.usuarioActual
            .filterNotNull()
            .flatMapLatest { usuario -> obtenerTrabajosPriorizadosUseCase(usuario.id) }
            .onEach { pendientes ->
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
