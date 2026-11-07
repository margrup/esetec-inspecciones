package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Usuario
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val usuarioActual: Flow<Usuario?>

    /** Observa la lista de usuarios con rol de inspector registrados en la app/base de datos. */
    fun observarInspectores(): Flow<List<Usuario>>

    /** Observa la lista de usuarios con rol de dibujante registrados en la app/base de datos. */
    fun observarDibujantes(): Flow<List<Usuario>>

    suspend fun iniciarSesion(email: String, clave: String): Result<Usuario>

    /**
     * Al abrir la app: si quedó una sesión iniciada, la recupera junto con el perfil, sin necesitar
     * conexión. Devuelve null si hay que pasar por el Login.
     */
    suspend fun restaurarSesion(): Usuario?

    /** Cierra la sesión y borra el perfil guardado en el celular. */
    suspend fun cerrarSesion()
}
