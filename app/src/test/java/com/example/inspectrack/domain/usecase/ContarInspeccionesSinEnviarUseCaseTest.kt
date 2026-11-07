package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ContarInspeccionesSinEnviarUseCaseTest {

    private class FakeAuthRepository(usuario: Usuario?) : AuthRepository {
        override val usuarioActual: Flow<Usuario?> = MutableStateFlow(usuario)
        override fun observarInspectores(): Flow<List<Usuario>> = flowOf(emptyList())
        override fun observarDibujantes(): Flow<List<Usuario>> = flowOf(emptyList())
        override suspend fun iniciarSesion(email: String, clave: String): Result<Usuario> =
            Result.failure(UnsupportedOperationException())
        override suspend fun restaurarSesion(): Usuario? = null
        override suspend fun cerrarSesion() {}
    }

    /** Devuelve la cantidad configurada para cada inspector y registra a quién se consultó. */
    private class FakeResultadoRepository(
        private val sinEnviarPorInspector: Map<String, Int>
    ) : ResultadoRepository {
        val consultados = mutableListOf<String>()
        override fun observarPorPit(nroPit: String): Flow<Resultado?> = flowOf(null)
        override fun observarPorTrabajo(trabajoId: String): Flow<Resultado?> = flowOf(null)
        override suspend fun registrar(resultado: Resultado) {}
        override suspend fun contarSinEnviar(inspectorId: String): Int {
            consultados += inspectorId
            return sinEnviarPorInspector[inspectorId] ?: 0
        }
    }

    private val inspector = Usuario(id = "insp1", nombre = "Juan", rol = Rol.INSPECTOR, zona = Zona.CAPITAL)

    @Test
    fun invoke_cuentaLosResultadosSinEnviarDelUsuarioLogueado() = runTest {
        val resultados = FakeResultadoRepository(mapOf("insp1" to 2, "insp2" to 5))
        val useCase = ContarInspeccionesSinEnviarUseCase(FakeAuthRepository(inspector), resultados)

        assertEquals(2, useCase())
        assertEquals(listOf("insp1"), resultados.consultados)
    }

    @Test
    fun invoke_sinUsuarioLogueado_devuelveCeroSinConsultar() = runTest {
        val resultados = FakeResultadoRepository(mapOf("insp1" to 2))
        val useCase = ContarInspeccionesSinEnviarUseCase(FakeAuthRepository(null), resultados)

        assertEquals(0, useCase())
        assertEquals(emptyList<String>(), resultados.consultados)
    }
}
