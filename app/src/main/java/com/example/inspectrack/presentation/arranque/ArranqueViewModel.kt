package com.example.inspectrack.presentation.arranque

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Qué hacer al abrir la app. */
sealed interface EstadoArranque {
    /** Todavía se está revisando si quedó una sesión iniciada. */
    data object Verificando : EstadoArranque

    /** Había sesión: se entra directo, sin Login. */
    data class SesionRecuperada(val usuario: Usuario) : EstadoArranque

    /** No hay sesión (o no se pudo recuperar el perfil): hay que pasar por el Login. */
    data object IrAlLogin : EstadoArranque
}

class ArranqueViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoArranque>(EstadoArranque.Verificando)
    val estado: StateFlow<EstadoArranque> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val usuario = authRepository.restaurarSesion()
            _estado.value = if (usuario != null) EstadoArranque.SesionRecuperada(usuario) else EstadoArranque.IrAlLogin
        }
    }
}
