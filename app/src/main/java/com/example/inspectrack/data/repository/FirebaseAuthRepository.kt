package com.example.inspectrack.data.repository

import android.util.Log
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Login real con Firebase Authentication (email y contraseña).
 *
 * El perfil (nombre, rol y zona) se lee de Firestore: colección "usuarios", documento con id = uid.
 * Si el documento no existe o tiene datos inválidos, se cierra la sesión de Firebase y el login falla,
 * para que nadie entre a la app sin un rol definido.
 */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    override val usuarioActual: Flow<Usuario?> = _usuarioActual.asStateFlow()

    override suspend fun iniciarSesion(email: String, clave: String): Result<Usuario> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), clave).await()
            val uid = authResult.user?.uid
                ?: return fallar("No se pudo iniciar sesión. Intentá de nuevo.")

            val documento = firestore.collection(COLECCION_USUARIOS).document(uid).get().await()
            if (!documento.exists()) {
                return fallar("Tu usuario no tiene un perfil asignado. Pedile a un administrador que lo cree.")
            }

            val nombre = documento.getString(CAMPO_NOMBRE)
            val rol = documento.getString(CAMPO_ROL)?.let { valor -> Rol.entries.find { it.name == valor } }
            val zona = documento.getString(CAMPO_ZONA)?.let { valor -> Zona.entries.find { it.name == valor } }
            if (nombre.isNullOrBlank() || rol == null || zona == null) {
                return fallar("El perfil de tu usuario está incompleto. Pedile a un administrador que lo revise.")
            }

            val usuario = Usuario(id = uid, nombre = nombre, rol = rol, zona = zona)
            _usuarioActual.value = usuario
            Result.success(usuario)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallar(mensajeDeError(e))
        }
    }

    override fun cerrarSesion() {
        auth.signOut()
        _usuarioActual.value = null
    }

    /** Deja la sesión cerrada (también en Firebase) y devuelve el error con un mensaje para mostrar. */
    private fun fallar(mensaje: String): Result<Usuario> {
        cerrarSesion()
        return Result.failure(IllegalStateException(mensaje))
    }

    private fun mensajeDeError(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> "Email o contraseña incorrectos"
        is FirebaseNetworkException -> "No hay conexión. Revisá tu Internet e intentá de nuevo."
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Esperá unos minutos e intentá de nuevo."
        is FirebaseFirestoreException ->
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "No tenés permiso para leer tu perfil. Pedile a un administrador que lo revise."
            } else {
                "No se pudo leer tu perfil. Intentá de nuevo."
            }
        else -> {
            // Error no previsto (por ejemplo, la API key bloquea Identity Toolkit): se registra la
            // excepción real para poder diagnosticarla con adb logcat -s InspecTrackAuth.
            Log.e(TAG, "Error desconocido al iniciar sesión", e)
            "No se pudo iniciar sesión. Intentá de nuevo."
        }
    }

    private companion object {
        const val TAG = "InspecTrackAuth"
        const val COLECCION_USUARIOS = "usuarios"
        const val CAMPO_NOMBRE = "nombre"
        const val CAMPO_ROL = "rol"
        const val CAMPO_ZONA = "zona"
    }
}
