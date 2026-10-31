package com.example.inspectrack.presentation.inspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Foto
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.model.puedeConfirmar
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.RegistrarResultadoUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class RegistrarViewModel(
    private val trabajoId: String,
    private val registrarResultadoUseCase: RegistrarResultadoUseCase,
    private val trabajoRepository: TrabajoRepository,
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _trabajo = MutableStateFlow<Trabajo?>(null)
    val trabajo: StateFlow<Trabajo?> = _trabajo.asStateFlow()

    private val _veredicto = MutableStateFlow<Veredicto?>(null)
    val veredicto: StateFlow<Veredicto?> = _veredicto.asStateFlow()

    private val _observaciones = MutableStateFlow("")
    val observaciones: StateFlow<String> = _observaciones.asStateFlow()

    private val _fotos = MutableStateFlow<List<Foto>>(emptyList())
    val fotos: StateFlow<List<Foto>> = _fotos.asStateFlow()

    private val _mostrarResumen = MutableStateFlow(false)
    val mostrarResumen: StateFlow<Boolean> = _mostrarResumen.asStateFlow()

    private val _resultadoExitoso = MutableStateFlow<Resultado?>(null)
    val resultadoExitoso: StateFlow<Resultado?> = _resultadoExitoso.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private var inspectorIdActual: String = "insp1"

    init {
        observarUsuarioYConectividad()
        cargarTrabajo()
    }

    private fun observarUsuarioYConectividad() {
        authRepository.usuarioActual
            .onEach { usuario ->
                if (usuario != null) {
                    inspectorIdActual = usuario.id
                }
            }.launchIn(viewModelScope)

        conectividadRepository.enLinea
            .onEach { enLinea ->
                _sinConexion.value = !enLinea
            }.launchIn(viewModelScope)
    }

    private fun cargarTrabajo() {
        viewModelScope.launch {
            _trabajo.value = trabajoRepository.obtener(trabajoId)
        }
    }

    fun seleccionarVeredicto(v: Veredicto) {
        _veredicto.value = v
    }

    fun actualizarObservaciones(texto: String) {
        _observaciones.value = texto
    }

    fun agregarFotoFalsa() {
        val nuevaFoto = Foto(
            rutaLocal = "file:///storage/emulated/0/Pictures/InspecTrack/foto_${System.currentTimeMillis()}.jpg",
            urlRemota = null,
            subida = false
        )
        _fotos.value = _fotos.value + nuevaFoto
    }

    fun eliminarFoto(index: Int) {
        if (index in _fotos.value.indices) {
            _fotos.value = _fotos.value.toMutableList().apply { removeAt(index) }
        }
    }

    fun abrirResumen() {
        if (puedeConfirmar(_veredicto.value, _observaciones.value)) {
            _mostrarResumen.value = true
        }
    }

    fun cerrarResumen() {
        _mostrarResumen.value = false
    }

    fun confirmarYEnviar() {
        val ver = _veredicto.value ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = registrarResultadoUseCase(
                trabajoId = trabajoId,
                inspectorId = inspectorIdActual,
                veredicto = ver,
                observaciones = _observaciones.value,
                fotos = _fotos.value
            )
            _isSubmitting.value = false
            if (res.isSuccess) {
                _resultadoExitoso.value = res.getOrNull()
                _mostrarResumen.value = false
            }
        }
    }
}
