package com.example.inspectrack.presentation.dibujante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.usecase.ObtenerTrabajosDibujanteUseCase
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ItemListaDibujante(val trabajo: Trabajo)

class DibujanteListaViewModel(
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository,
    private val obtenerTrabajosDibujanteUseCase: ObtenerTrabajosDibujanteUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<ItemListaDibujante>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<ItemListaDibujante>>> = _uiState.asStateFlow()

    private val _tabSeleccionada = MutableStateFlow(0) // 0: Pendientes, 1: Completados
    val tabSeleccionada: StateFlow<Int> = _tabSeleccionada.asStateFlow()

    private val _cantidadPendientes = MutableStateFlow(0)
    val cantidadPendientes: StateFlow<Int> = _cantidadPendientes.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _nombreUsuario = MutableStateFlow("")
    val nombreUsuario: StateFlow<String> = _nombreUsuario.asStateFlow()

    private val _inspeccionesSinEnviar = MutableStateFlow<Int?>(null)
    val inspeccionesSinEnviar: StateFlow<Int?> = _inspeccionesSinEnviar.asStateFlow()

    private var cargaJob: Job? = null
    private var dibujanteIdActual = ""
    private var esPrimerIngreso = true

    init {
        observarUsuarioYConectividad()
    }

    private fun observarUsuarioYConectividad() {
        authRepository.usuarioActual
            .onEach { usuario ->
                if (usuario != null) {
                    _nombreUsuario.value = usuario.nombre
                    dibujanteIdActual = usuario.id
                    cargarTrabajos()
                }
            }.launchIn(viewModelScope)

        conectividadRepository.enLinea
            .onEach { enLinea ->
                val conectandoAhora = _sinConexion.value && enLinea
                _sinConexion.value = !enLinea
                if (conectandoAhora) cargarTrabajos()
            }.launchIn(viewModelScope)
    }

    fun cargarTrabajos() {
        val enLinea = !sinConexion.value

        cargaJob?.cancel()
        cargaJob = combine(
            obtenerTrabajosDibujanteUseCase.pendientes(dibujanteIdActual),
            obtenerTrabajosDibujanteUseCase.completados(dibujanteIdActual)
        ) { pendientes, completados -> pendientes to completados }
            .onEach { (pendientes, completados) ->
                _cantidadPendientes.value = pendientes.size

                val listaFiltrada = if (_tabSeleccionada.value == 0) {
                    pendientes.map { ItemListaDibujante(trabajo = it) }
                } else {
                    completados.map { ItemListaDibujante(trabajo = it) }
                }
                val sinNingunTrabajo = pendientes.isEmpty() && completados.isEmpty()

                if (!enLinea && sinNingunTrabajo && esPrimerIngreso) {
                    _uiState.value = UiState.Error(
                        mensaje = "Necesitás conexión a Internet para cargar tus asignaciones por primera vez.",
                        tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION
                    )
                } else if (listaFiltrada.isEmpty()) {
                    _uiState.value = UiState.Empty
                } else {
                    _uiState.value = UiState.Content(listaFiltrada)
                }
                esPrimerIngreso = false
            }.launchIn(viewModelScope)
    }

    fun seleccionarTab(index: Int) {
        _tabSeleccionada.value = index
        cargarTrabajos()
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            authRepository.cerrarSesion()
        }
    }

    fun cerrarSesionSeguro() {
        cerrarSesion()
    }

    fun cancelarCierreSesion() {
        _inspeccionesSinEnviar.value = null
    }
}
