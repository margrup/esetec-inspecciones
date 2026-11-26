package com.example.inspectrack.presentation.dibujante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.usecase.ObtenerTrabajosDibujanteUseCase
import com.example.inspectrack.domain.usecase.TrabajosDibujante
import com.example.inspectrack.presentation.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    authRepository: AuthRepository,
    conectividadRepository: ConectividadRepository,
    obtenerTrabajosDibujanteUseCase: ObtenerTrabajosDibujanteUseCase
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

    init {
        conectividadRepository.enLinea
            .onEach { _sinConexion.value = !it }
            .launchIn(viewModelScope)

        @OptIn(ExperimentalCoroutinesApi::class)
        val trabajos = authRepository.usuarioActual
            .onEach { usuario -> _nombre.value = usuario?.nombre.orEmpty() }
            .map { it?.id }
            .distinctUntilChanged()
            .flatMapLatest { uid -> if (uid == null) emptyFlow() else obtenerTrabajosDibujanteUseCase(uid) }

        combine(trabajos, _tab) { lista: TrabajosDibujante, tab -> lista to tab }
            .onEach { (lista, tab) ->
                _cantidadParaDibujar.value = lista.paraDibujar.size
                val visibles = when (tab) {
                    TabDibujante.PARA_DIBUJAR -> lista.paraDibujar
                    TabDibujante.ENTREGADOS -> lista.entregados
                }
                _uiState.value = if (visibles.isEmpty()) UiState.Empty else UiState.Content(visibles)
            }
            .launchIn(viewModelScope)
    }

    fun seleccionarTab(tab: TabDibujante) {
        _tab.value = tab
    }
}
