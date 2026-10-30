package com.example.inspectrack.data.repository

import com.example.inspectrack.domain.repository.ConectividadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeConectividadRepository : ConectividadRepository {

    private val _enLinea = MutableStateFlow(true)
    override val enLinea: Flow<Boolean> = _enLinea.asStateFlow()

    fun setEnLinea(online: Boolean) {
        _enLinea.value = online
    }

    fun toggleConexion() {
        _enLinea.value = !_enLinea.value
    }
}
