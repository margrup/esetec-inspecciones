package com.example.inspectrack.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _usuarioInput = MutableStateFlow("jperez")
    val usuarioInput: StateFlow<String> = _usuarioInput.asStateFlow()

    private val _claveInput = MutableStateFlow("1234")
    val claveInput: StateFlow<String> = _claveInput.asStateFlow()

    private val _mostrarClave = MutableStateFlow(false)
    val mostrarClave: StateFlow<Boolean> = _mostrarClave.asStateFlow()

    private val _uiState = MutableStateFlow<UiState<Usuario?>>(UiState.Empty)
    val uiState: StateFlow<UiState<Usuario?>> = _uiState.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    init {
        observarConectividad()
    }

    private fun observarConectividad() {
        conectividadRepository.enLinea
            .onEach { enLinea ->
                _sinConexion.value = !enLinea
            }.launchIn(viewModelScope)
    }

    fun actualizarUsuario(texto: String) {
        _usuarioInput.value = texto
        if (_uiState.value is UiState.Error) {
            _uiState.value = UiState.Empty
        }
    }

    fun actualizarClave(texto: String) {
        _claveInput.value = texto
        if (_uiState.value is UiState.Error) {
            _uiState.value = UiState.Empty
        }
    }

    fun toggleMostrarClave() {
        _mostrarClave.value = !_mostrarClave.value
    }

    fun ingresar() {
        val usuario = _usuarioInput.value.trim()
        val clave = _claveInput.value.trim()

        if (usuario.isBlank() || clave.isBlank()) {
            _uiState.value = UiState.Error("Por favor ingrese usuario y contraseña", ErrorTipo.GENERICO)
            return
        }

        if (_sinConexion.value) {
            _uiState.value = UiState.Error(
                mensaje = "Se requiere conexión a Internet para ingresar por primera vez.",
                tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val resultado = authRepository.iniciarSesion(usuario, clave)
            if (resultado.isSuccess) {
                _uiState.value = UiState.Content(resultado.getOrNull())
            } else {
                _uiState.value = UiState.Error(
                    mensaje = "Usuario o contraseña incorrectos",
                    tipo = ErrorTipo.GENERICO
                )
            }
        }
    }
}
