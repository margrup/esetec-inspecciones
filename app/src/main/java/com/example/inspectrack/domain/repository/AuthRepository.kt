package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Usuario
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val usuarioActual: Flow<Usuario?>
    suspend fun iniciarSesion(usuario: String, clave: String): Result<Usuario>
    fun cerrarSesion()
}
