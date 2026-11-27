package com.example.inspectrack.presentation.dibujante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.usecase.ObtenerTrabajosDibujanteUseCase
import com.example.inspectrack.domain.usecase.TrabajosDibujante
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** Pestañas de la pantalla del dibujante. */
enum class TabDibujante { PARA_DIBUJAR, ENTREGADOS }

/**
 * Trabajos del dibujante logueado. La consulta va filtrada por su uid (las reglas de Firestore lo
 * exigen) y con la caché persistente sigue mostrando lo último sincronizado sin conexión.
 */
class DibujanteListaViewModel(
    private val authRepository: AuthRepository,
    private val conectividadRepository: ConectividadRepository,
    private val obtenerTrabajosDibujanteUseCase: ObtenerTrabajosDibujanteUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Trabajo>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Trabajo>>> = _uiState.asStateFlow()

    private val _tab = MutableStateFlow(TabDibujante.PARA_DIBUJAR)
    val tab: StateFlow<TabDibujante> = _tab.asStateFlow()

    private val _cantidadParaDibujar = MutableStateFlow(0)
    val cantidadParaDibujar: StateFlow<Int> = _cantidadParaDibujar.asStateFlow()

    private val _nombre = MutableStateFlow("")
    val nombre: StateFlow<String> = _nombre.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val primerIngreso = PrimerIngresoSinConexion(
        "Necesitás conexión a Internet para cargar tus dibujos por primera vez."
    )
    private var cargaJob: Job? = null

    init {
        conectividadRepository.enLinea
            .onEach { _sinConexion.value = !it }
            .launchIn(viewModelScope)
        cargarTrabajos()
    }

    fun seleccionarTab(tab: TabDibujante) {
        _tab.value = tab
    }

    fun reintentar() {
        _uiState.value = UiState.Loading
        cargarTrabajos()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun cargarTrabajos() {
        cargaJob?.cancel()
        val trabajos = authRepository.usuarioActual
            .onEach { usuario -> _nombre.value = usuario?.nombre.orEmpty() }
            .map { it?.id }
            .distinctUntilChanged()
            .flatMapLatest { uid -> if (uid == null) emptyFlow() else obtenerTrabajosDibujanteUseCase(uid) }

        cargaJob = combine(trabajos, _tab, conectividadRepository.enLinea) { lista: TrabajosDibujante, tab, enLinea ->
            Triple(lista, tab, enLinea)
        }
            .onEach { (lista, tab, enLinea) ->
                _cantidadParaDibujar.value = lista.paraDibujar.size
                val error = primerIngreso.evaluar(
                    enLinea = enLinea,
                    sinDatos = lista.paraDibujar.isEmpty() && lista.entregados.isEmpty()
                )
                if (error != null) {
                    _uiState.value = error
                    return@onEach
                }
                val visibles = when (tab) {
                    TabDibujante.PARA_DIBUJAR -> lista.paraDibujar
                    TabDibujante.ENTREGADOS -> lista.entregados
                }
                _uiState.value = if (visibles.isEmpty()) UiState.Empty else UiState.Content(visibles)
            }
            // Error de Firestore (por ejemplo, lectura rechazada): pantalla de error con "Reintentar".
            .catch { e -> _uiState.value = errorDeCarga(e, "No se pudieron cargar tus dibujos.") }
            .launchIn(viewModelScope)
    }
}
