package com.example.inspectrack.data.repository

import android.util.Log
import com.example.inspectrack.data.auth.PerfilGuardado
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Login real con Firebase Authentication (email y contraseña).
 *
 * El perfil (nombre, rol y zona) se lee de Firestore: colección "usuarios", documento con id = uid.
 * Si el documento no existe o tiene datos inválidos, se cierra la sesión de Firebase y el login falla,
 * para que nadie entre a la app sin un rol definido.
 *
 * Sesión recordada: Firebase Auth ya guarda la sesión en el celular. Además, el perfil se copia en
 * [PerfilGuardado] al loguearse, así al abrir la app se entra directo, aunque no haya conexión.
 */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val perfilGuardado: PerfilGuardado
) : AuthRepository {

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    override val usuarioActual: Flow<Usuario?> = _usuarioActual.asStateFlow()

    override fun observarInspectores(): Flow<List<Usuario>> =
        observarUsuarios(firestore.collection(COLECCION_USUARIOS).whereEqualTo(CAMPO_ROL, Rol.INSPECTOR.name))

    override fun observarDibujantes(zona: Zona): Flow<List<Usuario>> =
        observarUsuarios(
            firestore.collection(COLECCION_USUARIOS)
                .whereEqualTo(CAMPO_ROL, Rol.DIBUJANTE.name)
                .whereEqualTo(CAMPO_ZONA, zona.name)
        )

    private fun observarUsuarios(consulta: Query): Flow<List<Usuario>> = callbackFlow {
        val registro = consulta
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error al escuchar usuarios", error)
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }
                val usuarios = snapshot?.documents?.mapNotNull { doc ->
                    val uid = doc.id
                    val nombre = doc.getString(CAMPO_NOMBRE) ?: return@mapNotNull null
                    val rolStr = doc.getString(CAMPO_ROL) ?: return@mapNotNull null
                    val rol = Rol.entries.find { it.name == rolStr } ?: return@mapNotNull null
                    val zonaStr = doc.getString(CAMPO_ZONA) ?: return@mapNotNull null
                    val zona = Zona.entries.find { it.name == zonaStr } ?: return@mapNotNull null
                    Usuario(id = uid, nombre = nombre, rol = rol, zona = zona)
                }.orEmpty()
                trySend(usuarios)
            }
        awaitClose { registro.remove() }
    }

    /** Para actualizar el perfil en segundo plano sin demorar el arranque. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override suspend fun iniciarSesion(email: String, clave: String): Result<Usuario> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), clave).await()
            val uid = authResult.user?.uid
                ?: return fallar("No se pudo iniciar sesión. Intentá de nuevo.")

            val documento = perfilRef(uid).get().await()
            when (val perfil = interpretarPerfil(uid, documento)) {
                is Perfil.Invalido -> fallar(perfil.mensaje)
                is Perfil.Valido -> {
                    recordar(perfil.usuario)
                    Result.success(perfil.usuario)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallar(mensajeDeError(e))
        }
    }

    override suspend fun restaurarSesion(): Usuario? {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            perfilGuardado.borrar()
            return null
        }

        // 1) Copia en DataStore: no necesita conexión ni la caché de Firestore.
        val guardado = perfilGuardado.leer()
        if (guardado != null && guardado.id == uid) {
            _usuarioActual.value = guardado
            actualizarPerfilEnSegundoPlano(guardado)
            return guardado
        }

        // 2) Sin copia (por ejemplo, la sesión se inició con una versión anterior de la app):
        //    primero la caché de Firestore y, si no está ahí, el servidor.
        return try {
            when (val perfil = interpretarPerfil(uid, leerPerfilCacheOServidor(uid))) {
                is Perfil.Valido -> {
                    recordar(perfil.usuario)
                    perfil.usuario
                }
                is Perfil.Invalido -> {
                    Log.w(TAG, "Sesión guardada sin perfil válido: ${perfil.mensaje}")
                    cerrarSesion()
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin conexión y sin perfil en ningún lado: hay que pasar por el Login. La sesión de
            // Firebase no se cierra, por si es solo un problema de red.
            Log.w(TAG, "No se pudo recuperar el perfil al arrancar", e)
            null
        }
    }

    override suspend fun enviarRecuperacionClave(email: String): Result<Unit> = try {
        withTimeout(TIEMPO_MAXIMO_MS) {
            auth.sendPasswordResetEmail(email.trim()).await()
        }
        Result.success(Unit)
    } catch (e: FirebaseAuthInvalidUserException) {
        // El email no tiene cuenta: se responde igual que si se hubiera enviado (no revela cuentas).
        Result.success(Unit)
    } catch (e: CancellationException) {
        // withTimeout también termina acá (TimeoutCancellationException): sin respuesta a tiempo.
        if (e is TimeoutCancellationException) {
            Result.failure(IllegalStateException("No hay conexión. Revisá tu Internet e intentá de nuevo."))
        } else {
            throw e
        }
    } catch (e: Exception) {
        Result.failure(IllegalStateException(mensajeDeErrorRecuperacion(e)))
    }

    private fun mensajeDeErrorRecuperacion(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException -> "El email no es válido. Revisalo e intentá de nuevo."
        is FirebaseNetworkException -> "No hay conexión. Revisá tu Internet e intentá de nuevo."
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Esperá unos minutos e intentá de nuevo."
        else -> {
            Log.e(TAG, "Error desconocido al pedir el mail de recuperación", e)
            "No se pudo enviar el mail. Intentá de nuevo."
        }
    }

    override suspend fun cerrarSesion() {
        auth.signOut()
        _usuarioActual.value = null
        perfilGuardado.borrar()
    }

    private suspend fun recordar(usuario: Usuario) {
        _usuarioActual.value = usuario
        perfilGuardado.guardar(usuario)
    }

    /**
     * Si el administrador cambió el rol o la zona, la sesión recordada lo toma en el próximo arranque
     * con conexión. Si no hay red no pasa nada: queda el perfil guardado.
     */
    private fun actualizarPerfilEnSegundoPlano(guardado: Usuario) {
        scope.launch {
            try {
                val documento = withTimeout(TIEMPO_MAXIMO_MS) { perfilRef(guardado.id).get().await() }
                val perfil = interpretarPerfil(guardado.id, documento)
                // Se chequea que siga la misma sesión: el usuario pudo cerrar sesión mientras tanto.
                if (perfil is Perfil.Valido && perfil.usuario != guardado && auth.currentUser?.uid == guardado.id) {
                    recordar(perfil.usuario)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.i(TAG, "No se pudo actualizar el perfil (se usa el guardado): ${e.message}")
            }
        }
    }

    private suspend fun leerPerfilCacheOServidor(uid: String): DocumentSnapshot {
        val enCache = try {
            perfilRef(uid).get(Source.CACHE).await()
        } catch (e: FirebaseFirestoreException) {
            null // No está en la caché.
        }
        if (enCache != null && enCache.exists()) return enCache
        return withTimeout(TIEMPO_MAXIMO_MS) { perfilRef(uid).get(Source.SERVER).await() }
    }

    private fun perfilRef(uid: String) = firestore.collection(COLECCION_USUARIOS).document(uid)

    private fun interpretarPerfil(uid: String, documento: DocumentSnapshot): Perfil {
        if (!documento.exists()) {
            return Perfil.Invalido("Tu usuario no tiene un perfil asignado. Pedile a un administrador que lo cree.")
        }
        val nombre = documento.getString(CAMPO_NOMBRE)
        val rol = documento.getString(CAMPO_ROL)?.let { valor -> Rol.entries.find { it.name == valor } }
        val zona = documento.getString(CAMPO_ZONA)?.let { valor -> Zona.entries.find { it.name == valor } }
        if (nombre.isNullOrBlank() || rol == null || zona == null) {
            return Perfil.Invalido("El perfil de tu usuario está incompleto. Pedile a un administrador que lo revise.")
        }
        return Perfil.Valido(Usuario(id = uid, nombre = nombre, rol = rol, zona = zona))
    }

    private sealed interface Perfil {
        data class Valido(val usuario: Usuario) : Perfil
        data class Invalido(val mensaje: String) : Perfil
    }

    /** Deja la sesión cerrada (también en Firebase) y devuelve el error con un mensaje para mostrar. */
    private suspend fun fallar(mensaje: String): Result<Usuario> {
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
        const val TIEMPO_MAXIMO_MS = 10_000L
    }
}
