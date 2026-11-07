package com.example.inspectrack.presentation.dibujante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DibujanteDetalleViewModel(
    private val trabajoId: String,
    private val trabajoRepository: TrabajoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<Trabajo>>(UiState.Loading)
    val uiState: StateFlow<UiState<Trabajo>> = _uiState.asStateFlow()

    private val _finalizando = MutableStateFlow(false)
    val finalizando: StateFlow<Boolean> = _finalizando.asStateFlow()

    init {
        cargarTrabajo()
    }

    private fun cargarTrabajo() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val trabajo = trabajoRepository.obtener(trabajoId)
            if (trabajo != null) {
                _uiState.value = UiState.Content(trabajo)
            } else {
                _uiState.value = UiState.Error("No se encontró el trabajo")
            }
        }
    }

    fun finalizarDibujo(archivoUri: String) {
        val currentState = _uiState.value
        if (currentState is UiState.Content) {
            viewModelScope.launch {
                _finalizando.value = true
                val trabajoActualizado = currentState.data.copy(
                    estado = EstadoTrabajo.REVISADO_DIBUJANTE,
                    archivoCadUrl = archivoUri
                )
                trabajoRepository.guardar(trabajoActualizado)
                _finalizando.value = false
                cargarTrabajo()
            }
        }
    }
}
