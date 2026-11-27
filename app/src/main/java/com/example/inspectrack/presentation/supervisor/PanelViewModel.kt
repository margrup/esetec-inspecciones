package com.example.inspectrack.presentation.supervisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.inspeccionCompletada
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Urgencia
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.urgencia
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.usecase.CambiarDibujanteUseCase
import com.example.inspectrack.domain.usecase.CancelarDerivacionUseCase
import com.example.inspectrack.domain.usecase.DerivarADibujoUseCase
import com.example.inspectrack.presentation.PrimerIngresoSinConexion
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.errorDeCarga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.Instant

data class ItemTrabajoPanel(
    val trabajo: Trabajo,
    val resultado: Resultado? = null,
    val inspectorNombre: String? = null,
    val urgencia: Urgencia = Urgencia.EN_PLAZO
)

/** Estado del botón "Cargar datos de demo" (solo builds debug). */
sealed interface EstadoDatosDemo {
    data object Inactivo : EstadoDatosDemo
    data object Cargando : EstadoDatosDemo
    data class Listo(val mensaje: String) : EstadoDatosDemo
    data class Fallo(val mensaje: String) : EstadoDatosDemo
}

class PanelViewModel(
    private val trabajoRepository: TrabajoRepository,
    private val resultadoRepository: ResultadoRepository,
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository,
    private val derivarADibujoUseCase: DerivarADibujoUseCase,
    private val cambiarDibujanteUseCase: CambiarDibujanteUseCase,
    private val cancelarDerivacionUseCase: CancelarDerivacionUseCase,
    /** null = el botón de datos de demo no se muestra (builds release o repositorios Fake). */
    private val cargarDatosDemo: (suspend () -> Result<String>)? = null
) : ViewModel() {

    val datosDemoDisponible: Boolean = cargarDatosDemo != null

    private val _estadoDatosDemo = MutableStateFlow<EstadoDatosDemo>(EstadoDatosDemo.Inactivo)
    val estadoDatosDemo: StateFlow<EstadoDatosDemo> = _estadoDatosDemo.asStateFlow()

    fun cargarDatosDemo() {
        val cargar = cargarDatosDemo ?: return
        if (_estadoDatosDemo.value is EstadoDatosDemo.Cargando) return
        viewModelScope.launch {
            _estadoDatosDemo.value = EstadoDatosDemo.Cargando
            cargar()
                .onSuccess { _estadoDatosDemo.value = EstadoDatosDemo.Listo(it) }
                .onFailure { _estadoDatosDemo.value = EstadoDatosDemo.Fallo(it.message ?: "Error desconocido") }
        }
    }

    private val _uiState = MutableStateFlow<UiState<List<ItemTrabajoPanel>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<ItemTrabajoPanel>>> = _uiState.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    /** Zona para mostrar ("Capital", "Provincia"). Vacía hasta que se conoce el usuario. */
    private val _zonaSupervisor = MutableStateFlow("")
    val zonaSupervisor: StateFlow<String> = _zonaSupervisor.asStateFlow()

    private val _contadorPendientes = MutableStateFlow(0)
    val contadorPendientes: StateFlow<Int> = _contadorPendientes.asStateFlow()

    private val _contadorPorVencer = MutableStateFlow(0)
    val contadorPorVencer: StateFlow<Int> = _contadorPorVencer.asStateFlow()

    private val _contadorVencidos = MutableStateFlow(0)
    val contadorVencidos: StateFlow<Int> = _contadorVencidos.asStateFlow()

    private val _inspectorFiltro = MutableStateFlow<String?>(null) // null = Todos
    val inspectorFiltro: StateFlow<String?> = _inspectorFiltro.asStateFlow()

    private val _filtroPorVencer = MutableStateFlow(false)
    val filtroPorVencer: StateFlow<Boolean> = _filtroPorVencer.asStateFlow()

    private val _listaInspectores = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val listaInspectores: StateFlow<List<Pair<String, String>>> = _listaInspectores.asStateFlow()

    /** Dibujantes de la zona del supervisor, para "Derivar a dibujo". */
    private val _listaDibujantes = MutableStateFlow<List<Usuario>>(emptyList())
    val listaDibujantes: StateFlow<List<Usuario>> = _listaDibujantes.asStateFlow()

    /** Mensaje de error de la última derivación (se muestra una vez y se limpia). */
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    // Antes del init: cargarPanel() los usa y las propiedades se inicializan en orden.
    private var cargaJob: Job? = null
    private val primerIngreso = PrimerIngresoSinConexion(
        "Necesitás conexión a Internet para cargar los trabajos de tu zona por primera vez."
    )

    init {
        observarUsuarioYConectividad()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observarUsuarioYConectividad() {
        authRepository.usuarioActual
            .onEach { usuario ->
                if (usuario != null) {
                    _zonaSupervisor.value = usuario.zona.name.lowercase().replaceFirstChar { it.uppercase() }
                }
            }.launchIn(viewModelScope)

        authRepository.usuarioActual
            .map { it?.zona }
            .distinctUntilChanged()
            .flatMapLatest { zona -> if (zona == null) flowOf(emptyList()) else authRepository.observarDibujantes(zona) }
            .onEach { _listaDibujantes.value = it }
            .launchIn(viewModelScope)

        authRepository.observarInspectores()
            .onEach { inspectores ->
                _listaInspectores.value = inspectores.map { it.id to it.nombre }
            }.launchIn(viewModelScope)

        conectividadRepository.enLinea
            .onEach { enLinea ->
                _sinConexion.value = !enLinea
            }.launchIn(viewModelScope)

        cargarPanel()
    }

    /** Escucha los trabajos y aplica los filtros. Si la lectura falla, muestra el error con "Reintentar". */
    private fun cargarPanel() {
        cargaJob?.cancel()
        cargaJob = combine(
            trabajoRepository.observarTodos(),
            _inspectorFiltro,
            _filtroPorVencer,
            _listaInspectores,
            conectividadRepository.enLinea
        ) { trabajos, inspectorId, soloPorVencer, _, enLinea ->
            val error = primerIngreso.evaluar(enLinea, sinDatos = trabajos.isEmpty())
            if (error != null) {
                _uiState.value = error
            } else {
                actualizarPanel(trabajos, inspectorId, soloPorVencer)
            }
        }
            .catch { e -> _uiState.value = errorDeCarga(e, "No se pudieron cargar los trabajos del panel.") }
            .launchIn(viewModelScope)
    }

    fun derivarADibujo(trabajoId: String, dibujante: Usuario) {
        viewModelScope.launch {
            derivarADibujoUseCase(trabajoId, dibujante)
                .onFailure { _mensaje.value = it.message ?: "No se pudo derivar el trabajo." }
        }
    }

    fun cambiarDibujante(trabajoId: String, dibujante: Usuario) {
        viewModelScope.launch {
            cambiarDibujanteUseCase(trabajoId, dibujante)
                .onFailure { _mensaje.value = it.message ?: "No se pudo cambiar el dibujante." }
        }
    }

    fun cancelarDerivacion(trabajoId: String) {
        viewModelScope.launch {
            cancelarDerivacionUseCase(trabajoId)
                .onFailure { _mensaje.value = it.message ?: "No se pudo cancelar la derivación." }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    fun seleccionarInspectorFiltro(inspectorId: String?) {
        _inspectorFiltro.value = inspectorId
    }

    fun toggleFiltroPorVencer() {
        _filtroPorVencer.value = !_filtroPorVencer.value
    }

    fun quitarFiltros() {
        _inspectorFiltro.value = null
        _filtroPorVencer.value = false
    }

    fun reintentar() {
        _uiState.value = UiState.Loading
        cargarPanel()
    }

    private suspend fun actualizarPanel(
        todos: List<Trabajo>,
        inspectorIdFiltro: String?,
        soloPorVencer: Boolean
    ) {
        val ahora = Instant.now()

        // Contadores globales
        val pendientesTotal = todos.filter { it.estado == EstadoTrabajo.PENDIENTE }
        _contadorPendientes.value = pendientesTotal.size
        _contadorPorVencer.value = pendientesTotal.count { it.urgencia(ahora) == Urgencia.VENCE_PRONTO }
        _contadorVencidos.value = pendientesTotal.count { it.urgencia(ahora) == Urgencia.VENCIDO }

        // Filtrado de la lista mostrada
        var filtrados = todos
        if (inspectorIdFiltro != null) {
            filtrados = filtrados.filter { it.inspectorId == inspectorIdFiltro }
        }
        if (soloPorVencer) {
            filtrados = filtrados.filter { it.estado == EstadoTrabajo.PENDIENTE && it.urgencia(ahora) == Urgencia.VENCE_PRONTO }
        }

        if (filtrados.isEmpty()) {
            _uiState.value = UiState.Empty
            return
        }

        val items = filtrados.map { trabajo ->
            val resultado = if (trabajo.estado.inspeccionCompletada) {
                resultadoRepository.observarPorTrabajo(trabajo.id).firstOrNull()
            } else null

            val nombreInsp = if (trabajo.inspectorId != null) {
                _listaInspectores.value.find { it.first == trabajo.inspectorId }?.second ?: trabajo.inspectorId
            } else {
                "Sin asignar"
            }

            ItemTrabajoPanel(
                trabajo = trabajo,
                resultado = resultado,
                inspectorNombre = nombreInsp,
                urgencia = trabajo.urgencia(ahora)
            )
        }

        _uiState.value = UiState.Content(items)
    }
}
