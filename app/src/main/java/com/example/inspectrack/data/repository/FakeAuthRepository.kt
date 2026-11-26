package com.example.inspectrack.data.repository

import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

class FakeAuthRepository : AuthRepository {

    // Usuarios de prueba para tests y previews (sin Firebase). La clave puede ser cualquiera de 4+ caracteres.
    private val usuarios = mapOf(
        "jperez@inspectrack.test" to Usuario(
            id = "insp1",
            nombre = "Juan Pérez",
            rol = Rol.INSPECTOR,
            zona = Zona.CAPITAL
        ),
        "dibujante@inspectrack.test" to Usuario(
            id = "dib1",
            nombre = "Carlos Ruiz",
            rol = Rol.DIBUJANTE,
            zona = Zona.CAPITAL
        ),
        "supervisor@inspectrack.test" to Usuario(
            id = "sup1",
            nombre = "Carlos Gómez (Supervisor)",
            rol = Rol.SUPERVISOR,
            zona = Zona.CAPITAL
        )
    )

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    override val usuarioActual: Flow<Usuario?> = _usuarioActual.asStateFlow()

    override fun observarInspectores(): Flow<List<Usuario>> =
        flowOf(usuarios.values.filter { it.rol == Rol.INSPECTOR })

    override fun observarDibujantes(zona: Zona): Flow<List<Usuario>> =
        flowOf(usuarios.values.filter { it.rol == Rol.DIBUJANTE && it.zona == zona })

    override suspend fun iniciarSesion(email: String, clave: String): Result<Usuario> {
        if (clave.length < 4) {
            return Result.failure(IllegalArgumentException("La clave debe tener al menos 4 caracteres"))
        }

        val usuarioEncontrado = usuarios[email.lowercase().trim()]
        return if (usuarioEncontrado != null) {
            _usuarioActual.value = usuarioEncontrado
            Result.success(usuarioEncontrado)
        } else {
            Result.failure(IllegalArgumentException("Email o contraseña incorrectos"))
        }
    }

    /** Sin Firebase no se manda ningún mail: se responde como si se hubiera enviado. */
    override suspend fun enviarRecuperacionClave(email: String): Result<Unit> = Result.success(Unit)

    /** Los Fake viven en memoria: al abrir la app no hay sesión que recuperar. */
    override suspend fun restaurarSesion(): Usuario? = _usuarioActual.value

    override suspend fun cerrarSesion() {
        _usuarioActual.value = null
    }
}
