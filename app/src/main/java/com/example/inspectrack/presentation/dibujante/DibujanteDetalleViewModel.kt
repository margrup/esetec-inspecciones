package com.example.inspectrack.presentation.dibujante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.EntregarDibujoUseCase
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.Instant

data class DetalleDibujante(
    val trabajo: Trabajo,
    /** Resultado del inspector (veredicto, observaciones, quién lo hizo y fotos). */
    val resultado: Resultado? = null,
    /**
     * true cuando ya se terminó de buscar el resultado. Distingue "cargando" (false) de
     * "no se encontró" (true con [resultado] en null).
     */
    val resultadoBuscado: Boolean = false
)

class DibujanteDetalleViewModel(
    private val trabajoId: String,
    private val trabajoRepository: TrabajoRepository,
    private val resultadoRepository: ResultadoRepository,
    private val authRepository: AuthRepository,
    conectividadRepository: ConectividadRepository,
    private val entregarDibujoUseCase: EntregarDibujoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<DetalleDibujante>>(UiState.Loading)
    val uiState: StateFlow<UiState<DetalleDibujante>> = _uiState.asStateFlow()

    private val _cadUrl = MutableStateFlow("")
    val cadUrl: StateFlow<String> = _cadUrl.asStateFlow()
    private val _observacion = MutableStateFlow("")
    val observacion: StateFlow<String> = _observacion.asStateFlow()

    /** Error del link o de la entrega; null = sin error. */
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _enviando = MutableStateFlow(false)
    val enviando: StateFlow<Boolean> = _enviando.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private var cargaJob: Job? = null

    init {
        conectividadRepository.enLinea
            .onEach { _sinConexion.value = !it }
            .launchIn(viewModelScope)
        cargar()
    }

    fun cargar() {
        cargaJob?.cancel()
        cargaJob = viewModelScope.launch {
            _uiState.value = UiState.Loading
            val trabajo = trabajoRepository.obtener(trabajoId)
            if (trabajo == null) {
                _uiState.value = UiState.Error("No se pudo cargar el trabajo.")
                return@launch
            }
            _uiState.value = UiState.Content(DetalleDibujante(trabajo))
            // Se sigue escuchando: las fotos pueden terminar de subirse mientras está abierto.
            // Emite null si el resultado no existe o no se pudo leer: ahí se muestra "no se encontró".
            resultadoRepository.observarPorTrabajo(trabajoId).collect { resultado ->
                val actual = (_uiState.value as? UiState.Content)?.data ?: return@collect
                _uiState.value = UiState.Content(actual.copy(resultado = resultado, resultadoBuscado = true))
            }
        }
    }

    fun onCadUrlChange(valor: String) {
        _cadUrl.value = valor
        _error.value = null
    }

    fun onObservacionChange(valor: String) {
        _observacion.value = valor
    }


    fun marcarEntregado() {
        val actual = (_uiState.value as? UiState.Content)?.data ?: return
        if (_enviando.value) return
        viewModelScope.launch {
            _enviando.value = true
            val dibujanteId = authRepository.usuarioActual.first()?.id.orEmpty()
            val fecha = Instant.now()
            entregarDibujoUseCase(trabajoId, dibujanteId, cadUrl.value, observacion.value, fecha)
                .onSuccess {
                    // La escritura no espera al servidor (anda sin conexión): se muestra ya entregado.
                    _uiState.value = UiState.Content(
                        actual.copy(
                            trabajo = actual.trabajo.copy(
                                estado = EstadoTrabajo.DIBUJO_ENTREGADO,
                                cadUrl = cadUrl.value.trim(),
                                observacionDibujo = observacion.value.trim().ifBlank { null },
                                fechaEntregaDibujo = fecha
                            )
                        )
                    )
                }
                .onFailure { _error.value = it.message }
            _enviando.value = false
        }
    }
}
