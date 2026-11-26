package com.example.inspectrack.presentation.login

import com.example.inspectrack.data.repository.FakeConectividadRepository
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelRecuperacionTest {

    /** Devuelve [respuesta] y registra los emails a los que se pidió el mail. */
    private class FakeAuthRepository(
        private val respuesta: Result<Unit> = Result.success(Unit)
    ) : AuthRepository {
        val pedidos = mutableListOf<String>()
        override val usuarioActual: Flow<Usuario?> = flowOf(null)
        override fun observarInspectores(): Flow<List<Usuario>> = flowOf(emptyList())
        override fun observarDibujantes(zona: Zona): Flow<List<Usuario>> = flowOf(emptyList())
        override suspend fun iniciarSesion(email: String, clave: String): Result<Usuario> =
            Result.failure(UnsupportedOperationException())
        override suspend fun enviarRecuperacionClave(email: String): Result<Unit> {
            pedidos += email
            return respuesta
        }
        override suspend fun restaurarSesion(): Usuario? = null
        override suspend fun cerrarSesion() {}
    }

    private val conectividad = FakeConectividadRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun abrir_usaElEmailDelLogin() {
        val vm = LoginViewModel(FakeAuthRepository(), conectividad)
        vm.actualizarEmail("  jperez@esetec.com.ar ")

        vm.abrirRecuperacion()

        assertEquals("jperez@esetec.com.ar", vm.emailRecuperacion.value)
        assertEquals(EstadoRecuperacion.Editando(), vm.recuperacion.value)
    }

    @Test
    fun emailValido_conConexion_quedaEnviado() {
        val auth = FakeAuthRepository()
        val vm = LoginViewModel(auth, conectividad)
        vm.abrirRecuperacion()
        vm.actualizarEmailRecuperacion("jperez@esetec.com.ar")

        vm.enviarRecuperacion()

        assertEquals(EstadoRecuperacion.Enviado("jperez@esetec.com.ar"), vm.recuperacion.value)
        assertEquals(listOf("jperez@esetec.com.ar"), auth.pedidos)
    }

    @Test
    fun emailInvalido_noLlamaAFirebaseYAvisa() {
        val auth = FakeAuthRepository()
        val vm = LoginViewModel(auth, conectividad)
        vm.abrirRecuperacion()
        vm.actualizarEmailRecuperacion("jperez@")

        vm.enviarRecuperacion()

        val estado = vm.recuperacion.value as EstadoRecuperacion.Editando
        assertTrue(estado.error!!.contains("no es válido"))
        assertTrue(auth.pedidos.isEmpty())
    }

    @Test
    fun sinConexion_noLlamaAFirebaseYAvisa() {
        val auth = FakeAuthRepository()
        conectividad.setEnLinea(false)
        val vm = LoginViewModel(auth, conectividad)
        vm.abrirRecuperacion()
        vm.actualizarEmailRecuperacion("jperez@esetec.com.ar")

        vm.enviarRecuperacion()

        assertEquals(EstadoRecuperacion.Editando(MENSAJE_RECUPERACION_SIN_CONEXION), vm.recuperacion.value)
        assertTrue(auth.pedidos.isEmpty())
    }

    @Test
    fun errorDeFirebase_muestraSuMensaje() {
        val auth = FakeAuthRepository(Result.failure(IllegalStateException("Demasiados intentos.")))
        val vm = LoginViewModel(auth, conectividad)
        vm.abrirRecuperacion()
        vm.actualizarEmailRecuperacion("jperez@esetec.com.ar")

        vm.enviarRecuperacion()

        assertEquals(EstadoRecuperacion.Editando("Demasiados intentos."), vm.recuperacion.value)
    }
}
