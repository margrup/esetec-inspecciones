package com.example.inspectrack.presentation.inspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.inspeccionCompletada
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.VerHistorialUseCase
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class DetalleUiData(
    val trabajo: Trabajo,
    val resultadoAnterior: Resultado? = null,
    val resultadoActual: Resultado? = null
)

class DetalleViewModel(
    private val trabajoId: String,
    private val trabajoRepository: TrabajoRepository,
    private val verHistorialUseCase: VerHistorialUseCase,
    private val resultadoRepository: ResultadoRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<DetalleUiData>>(UiState.Loading)
    val uiState: StateFlow<UiState<DetalleUiData>> = _uiState.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    init {
        observarConectividad()
        cargarDetalle()
    }

    private fun observarConectividad() {
        conectividadRepository.enLinea
            .onEach { enLinea ->
                _sinConexion.value = !enLinea
            }.launchIn(viewModelScope)
    }

    private var cargaJob: Job? = null

    fun cargarDetalle() {
        cargaJob?.cancel()
        cargaJob = viewModelScope.launch {
            _uiState.value = UiState.Loading
            val trabajo = trabajoRepository.obtener(trabajoId)
            if (trabajo == null) {
                // Sin conexión, null casi siempre es que el trabajo nunca se guardó en el celular.
                val enLinea = conectividadRepository.enLinea.first()
                _uiState.value = if (enLinea) {
                    UiState.Error("No se encontró el trabajo.")
                } else {
                    UiState.Error(
                        mensaje = "Este trabajo todavía no está guardado en el celular. " +
                            "Necesitás conexión a Internet para verlo.",
                        tipo = ErrorTipo.SIN_CONEXION
                    )
                }
                return@launch
            }

            val datos = DetalleUiData(
                trabajo = trabajo,
                resultadoAnterior = verHistorialUseCase(trabajo)
            )

            if (trabajo.estado.inspeccionCompletada) {
                // Se sigue escuchando: cuando terminan de subir las fotos, el chip pasa solo de
                // "Pendiente de sincronizar" a "Sincronizado".
                resultadoRepository.observarPorTrabajo(trabajo.id).collect { resultado ->
                    _uiState.value = UiState.Content(datos.copy(resultadoActual = resultado))
                }
            } else {
                _uiState.value = UiState.Content(datos)
            }
        }
    }
}
