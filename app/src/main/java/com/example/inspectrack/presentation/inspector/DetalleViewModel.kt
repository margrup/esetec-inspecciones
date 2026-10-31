package com.example.inspectrack.presentation.inspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.VerHistorialUseCase
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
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

    fun cargarDetalle() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val trabajo = trabajoRepository.obtener(trabajoId)
            if (trabajo == null) {
                _uiState.value = UiState.Error("No se encontró el trabajo especificado")
                return@launch
            }

            val resultadoAnterior = verHistorialUseCase(trabajo)
            val resultadoActual = if (trabajo.estado == EstadoTrabajo.COMPLETADO) {
                resultadoRepository.observarPorTrabajo(trabajo.id).firstOrNull()
            } else null

            _uiState.value = UiState.Content(
                DetalleUiData(
                    trabajo = trabajo,
                    resultadoAnterior = resultadoAnterior,
                    resultadoActual = resultadoActual
                )
            )
        }
    }
}
