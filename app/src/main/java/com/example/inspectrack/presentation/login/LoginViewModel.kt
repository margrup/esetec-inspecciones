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

/**
 * El Login solo aparece si no hay sesión guardada en el celular (primer ingreso o después de cerrar
 * sesión), y para entrar hace falta internet.
 */
const val MENSAJE_PRIMER_INGRESO_SIN_CONEXION = "Necesitás conexión la primera vez para descargar tus trabajos"

/** Diálogo "¿Olvidaste tu contraseña?". */
sealed interface EstadoRecuperacion {
    /** Cerrado. */
    data object Oculto : EstadoRecuperacion
    /** Abierto, esperando el email. [error] = por qué no se pudo enviar (null si no hubo error). */
    data class Editando(val error: String? = null) : EstadoRecuperacion
    data object Enviando : EstadoRecuperacion
    data class Enviado(val email: String) : EstadoRecuperacion
}

const val MENSAJE_RECUPERACION_SIN_CONEXION = "No hay conexión. Conectate a Internet para recuperar tu contraseña."

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository
) : ViewModel() {

    private val _emailInput = MutableStateFlow("")
    val emailInput: StateFlow<String> = _emailInput.asStateFlow()

    private val _claveInput = MutableStateFlow("")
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
                // Volvió la conexión: el aviso de "sin conexión" ya no corresponde.
                val estado = _uiState.value
                if (enLinea && estado is UiState.Error && estado.tipo == ErrorTipo.PRIMER_INGRESO_SIN_CONEXION) {
                    _uiState.value = UiState.Empty
                }
            }.launchIn(viewModelScope)
    }

    fun actualizarEmail(texto: String) {
        _emailInput.value = texto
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
        if (_uiState.value is UiState.Loading) return

        val email = _emailInput.value.trim()
        // La contraseña no se recorta: un espacio puede ser parte de ella.
        val clave = _claveInput.value

        if (email.isBlank() || clave.isBlank()) {
            _uiState.value = UiState.Error("Por favor ingresá email y contraseña", ErrorTipo.GENERICO)
            return
        }

        if (!FORMATO_EMAIL.matches(email)) {
            _uiState.value = UiState.Error("El email no tiene un formato válido", ErrorTipo.GENERICO)
            return
        }

        if (_sinConexion.value) {
            _uiState.value = UiState.Error(
                mensaje = MENSAJE_PRIMER_INGRESO_SIN_CONEXION,
                tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            authRepository.iniciarSesion(email, clave)
                .onSuccess { usuario -> _uiState.value = UiState.Content(usuario) }
                .onFailure { error ->
                    _uiState.value = UiState.Error(
                        mensaje = error.message ?: "Email o contraseña incorrectos",
                        tipo = ErrorTipo.GENERICO
                    )
                }
        }
    }

    // ---------- ¿Olvidaste tu contraseña? ----------

    private val _recuperacion = MutableStateFlow<EstadoRecuperacion>(EstadoRecuperacion.Oculto)
    val recuperacion: StateFlow<EstadoRecuperacion> = _recuperacion.asStateFlow()

    private val _emailRecuperacion = MutableStateFlow("")
    val emailRecuperacion: StateFlow<String> = _emailRecuperacion.asStateFlow()

    /** Abre el diálogo con el email que ya estaba escrito en el Login. */
    fun abrirRecuperacion() {
        _emailRecuperacion.value = _emailInput.value.trim()
        _recuperacion.value = EstadoRecuperacion.Editando()
    }

    fun actualizarEmailRecuperacion(texto: String) {
        _emailRecuperacion.value = texto
        if (_recuperacion.value is EstadoRecuperacion.Editando) {
            _recuperacion.value = EstadoRecuperacion.Editando()
        }
    }

    fun cerrarRecuperacion() {
        _recuperacion.value = EstadoRecuperacion.Oculto
    }

    fun enviarRecuperacion() {
        if (_recuperacion.value is EstadoRecuperacion.Enviando) return
        val email = _emailRecuperacion.value.trim()

        when {
            email.isBlank() -> {
                _recuperacion.value = EstadoRecuperacion.Editando("Escribí el email con el que entrás a la app.")
                return
            }
            !FORMATO_EMAIL.matches(email) -> {
                _recuperacion.value = EstadoRecuperacion.Editando("El email no es válido. Revisalo e intentá de nuevo.")
                return
            }
            _sinConexion.value -> {
                _recuperacion.value = EstadoRecuperacion.Editando(MENSAJE_RECUPERACION_SIN_CONEXION)
                return
            }
        }

        viewModelScope.launch {
            _recuperacion.value = EstadoRecuperacion.Enviando
            authRepository.enviarRecuperacionClave(email)
                .onSuccess { _recuperacion.value = EstadoRecuperacion.Enviado(email) }
                .onFailure {
                    _recuperacion.value = EstadoRecuperacion.Editando(it.message ?: "No se pudo enviar el mail. Intentá de nuevo.")
                }
        }
    }

    private companion object {
        // Chequeo básico (algo@algo.algo). La validación real la hace Firebase.
        // No se usa android.util.Patterns para que el ViewModel se pueda testear en la JVM.
        val FORMATO_EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
