package com.example.inspectrack.presentation.inspector

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Foto
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.model.puedeConfirmar
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.FotoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.RegistrarResultadoUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class RegistrarViewModel(
    private val trabajoId: String,
    private val registrarResultadoUseCase: RegistrarResultadoUseCase,
    private val trabajoRepository: TrabajoRepository,
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository,
    private val fotoRepository: FotoRepository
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

    /** Mientras se comprime una foto recién sacada. */
    private val _procesandoFoto = MutableStateFlow(false)
    val procesandoFoto: StateFlow<Boolean> = _procesandoFoto.asStateFlow()

    private val _errorFoto = MutableStateFlow<String?>(null)
    val errorFoto: StateFlow<String?> = _errorFoto.asStateFlow()

    /** Archivo temporal que la cámara está escribiendo en este momento. */
    private var rutaCamaraPendiente: String? = null

    /** Error del último envío (se muestra en el resumen). */
    private val _errorEnvio = MutableStateFlow<String?>(null)
    val errorEnvio: StateFlow<String?> = _errorEnvio.asStateFlow()

    /** true = el resultado se registró sin conexión (queda en el celular hasta que vuelva). */
    private val _enviadoSinConexion = MutableStateFlow(false)
    val enviadoSinConexion: StateFlow<Boolean> = _enviadoSinConexion.asStateFlow()

    /** Inspector logueado. null hasta que se conoce (no se inventa un id por defecto). */
    private var inspectorActual: Usuario? = null

    init {
        observarUsuarioYConectividad()
        cargarTrabajo()
    }

    private fun observarUsuarioYConectividad() {
        authRepository.usuarioActual
            .filterNotNull()
            .onEach { usuario -> inspectorActual = usuario }
            .launchIn(viewModelScope)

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

    /**
     * Crea el archivo temporal donde la cámara va a escribir la foto y devuelve su ruta.
     * La pantalla abre la cámara con esa ruta y después llama a [fotoTomada].
     */
    fun prepararFoto(): String? {
        rutaCamaraPendiente?.let(fotoRepository::descartarArchivoCamara)
        return try {
            fotoRepository.crearArchivoParaCamara().also { rutaCamaraPendiente = it }
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo crear el archivo para la cámara", e)
            _errorFoto.value = "No se pudo abrir la cámara. Intentá de nuevo."
            null
        }
    }

    /** Resultado de la cámara: si se sacó la foto, se comprime y se agrega a la lista. */
    fun fotoTomada(exito: Boolean) {
        val ruta = rutaCamaraPendiente ?: return
        rutaCamaraPendiente = null
        if (!exito) {
            fotoRepository.descartarArchivoCamara(ruta)
            return
        }
        viewModelScope.launch {
            _procesandoFoto.value = true
            try {
                val foto = fotoRepository.guardarComprimida(ruta, trabajoId)
                _fotos.value = _fotos.value + foto
                _errorFoto.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo guardar la foto", e)
                _errorFoto.value = "No se pudo guardar la foto. Sacala de nuevo."
            } finally {
                _procesandoFoto.value = false
            }
        }
    }

    fun camaraNoDisponible() {
        rutaCamaraPendiente?.let(fotoRepository::descartarArchivoCamara)
        rutaCamaraPendiente = null
        _errorFoto.value = "No se encontró una app de cámara en el dispositivo."
    }

    fun eliminarFoto(index: Int) {
        val foto = _fotos.value.getOrNull(index) ?: return
        _fotos.value = _fotos.value.toMutableList().apply { removeAt(index) }
        fotoRepository.descartar(foto)
    }

    /**
     * Si el inspector sale de la pantalla sin enviar el resultado, sus fotos no van a subirse nunca:
     * se borran para no ocupar espacio. Las de un resultado enviado las borra el Worker al subirlas.
     */
    override fun onCleared() {
        rutaCamaraPendiente?.let(fotoRepository::descartarArchivoCamara)
        if (_resultadoExitoso.value == null) {
            _fotos.value.forEach(fotoRepository::descartar)
        }
    }

    fun abrirResumen() {
        if (!_procesandoFoto.value && puedeConfirmar(_veredicto.value, _observaciones.value)) {
            _mostrarResumen.value = true
        }
    }

    fun cerrarResumen() {
        if (_isSubmitting.value) return
        _errorEnvio.value = null
        _mostrarResumen.value = false
    }

    fun confirmarYEnviar() {
        if (_isSubmitting.value) return
        val ver = _veredicto.value ?: return
        val inspector = inspectorActual
        if (inspector == null) {
            _errorEnvio.value = "No se pudo identificar tu usuario. Volvé a ingresar e intentá de nuevo."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            _errorEnvio.value = null
            val sinConexionAlEnviar = _sinConexion.value
            val res = try {
                registrarResultadoUseCase(
                    trabajoId = trabajoId,
                    inspectorId = inspector.id,
                    veredicto = ver,
                    observaciones = _observaciones.value,
                    fotos = _fotos.value,
                    inspectorNombre = inspector.nombre
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo registrar el resultado", e)
                Result.failure(e)
            } finally {
                _isSubmitting.value = false
            }
            res
                .onSuccess {
                    _enviadoSinConexion.value = sinConexionAlEnviar
                    _resultadoExitoso.value = it
                    _mostrarResumen.value = false
                }
                .onFailure {
                    _errorEnvio.value = "No se pudo enviar el resultado. Intentá de nuevo."
                }
        }
    }

    private companion object {
        const val TAG = "InspecTrackFotos"
    }
}
