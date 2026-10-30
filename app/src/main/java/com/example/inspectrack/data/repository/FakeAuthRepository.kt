package com.example.inspectrack.data.repository

import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAuthRepository : AuthRepository {

    private val usuarios = mapOf(
        "jperez" to Usuario(
            id = "insp1",
            nombre = "Juan Pérez",
            rol = Rol.INSPECTOR,
            zona = Zona.CAPITAL
        ),
        "supervisor" to Usuario(
            id = "sup1",
            nombre = "Carlos Gómez (Supervisor)",
            rol = Rol.SUPERVISOR,
            zona = Zona.CAPITAL
        )
    )

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    override val usuarioActual: Flow<Usuario?> = _usuarioActual.asStateFlow()

    override suspend fun iniciarSesion(usuario: String, clave: String): Result<Usuario> {
        if (clave.length < 4) {
            return Result.failure(IllegalArgumentException("La clave debe tener al menos 4 caracteres"))
        }

        val usuarioEncontrado = usuarios[usuario.lowercase().trim()]
        return if (usuarioEncontrado != null) {
            _usuarioActual.value = usuarioEncontrado
            Result.success(usuarioEncontrado)
        } else {
            Result.failure(IllegalArgumentException("Credenciales inválidas"))
        }
    }

    override fun cerrarSesion() {
        _usuarioActual.value = null
    }
}
