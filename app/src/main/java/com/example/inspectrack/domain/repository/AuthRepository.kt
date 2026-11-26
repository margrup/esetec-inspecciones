package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val usuarioActual: Flow<Usuario?>

    /** Observa la lista de usuarios con rol de inspector registrados en la app/base de datos. */
    fun observarInspectores(): Flow<List<Usuario>>

    /** Usuarios con rol DIBUJANTE de la [zona] (el supervisor deriva solo a los de su zona). */
    fun observarDibujantes(zona: Zona): Flow<List<Usuario>>

    suspend fun iniciarSesion(email: String, clave: String): Result<Usuario>

    /**
     * Pide el mail para restablecer la contraseña. Por seguridad, si el email no está registrado
     * también se informa éxito (no se revela qué cuentas existen). El error trae un mensaje para
     * mostrar: email inválido, sin conexión, demasiados intentos, etc.
     */
    suspend fun enviarRecuperacionClave(email: String): Result<Unit>

    /**
     * Al abrir la app: si quedó una sesión iniciada, la recupera junto con el perfil, sin necesitar
     * conexión. Devuelve null si hay que pasar por el Login.
     */
    suspend fun restaurarSesion(): Usuario?

    /** Cierra la sesión y borra el perfil guardado en el celular. */
    suspend fun cerrarSesion()
}
