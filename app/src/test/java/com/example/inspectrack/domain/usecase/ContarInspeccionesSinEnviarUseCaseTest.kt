package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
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
        override fun observarDibujantes(zona: Zona): Flow<List<Usuario>> = flowOf(emptyList())
        override suspend fun iniciarSesion(email: String, clave: String): Result<Usuario> =
            Result.failure(UnsupportedOperationException())
        override suspend fun enviarRecuperacionClave(email: String): Result<Unit> = Result.success(Unit)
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

    /** Devuelve las entregas sin enviar configuradas para cada dibujante y registra a quién se consultó. */
    private class FakeTrabajoRepository(
        private val entregasPorDibujante: Map<String, Int> = emptyMap()
    ) : TrabajoRepository {
        val consultados = mutableListOf<String>()
        override fun observarDelInspector(inspectorId: String): Flow<List<Trabajo>> = flowOf(emptyList())
        override fun observarTodos(): Flow<List<Trabajo>> = flowOf(emptyList())
        override suspend fun obtener(id: String): Trabajo? = null
        override suspend fun obtenerPorPit(nroPit: String): Trabajo? = null
        override suspend fun guardar(trabajo: Trabajo) {}
        override suspend fun contarEntregasSinEnviar(dibujanteId: String): Int {
            consultados += dibujanteId
            return entregasPorDibujante[dibujanteId] ?: 0
        }
    }

    private val inspector = Usuario(id = "insp1", nombre = "Juan", rol = Rol.INSPECTOR, zona = Zona.CAPITAL)
    private val dibujante = Usuario(id = "dib1", nombre = "Carlos", rol = Rol.DIBUJANTE, zona = Zona.CAPITAL)
    private val supervisor = Usuario(id = "sup1", nombre = "Ana", rol = Rol.SUPERVISOR, zona = Zona.CAPITAL)

    @Test
    fun invoke_inspector_cuentaLosResultadosSinEnviarDelUsuarioLogueado() = runTest {
        val resultados = FakeResultadoRepository(mapOf("insp1" to 2, "insp2" to 5))
        val trabajos = FakeTrabajoRepository()
        val useCase = ContarInspeccionesSinEnviarUseCase(FakeAuthRepository(inspector), resultados, trabajos)

        assertEquals(SinEnviar(2, sonEntregasDeDibujo = false), useCase())
        assertEquals(listOf("insp1"), resultados.consultados)
        assertEquals(emptyList<String>(), trabajos.consultados)
    }

    @Test
    fun invoke_dibujante_cuentaLasEntregasDeDibujoSinEnviar() = runTest {
        val resultados = FakeResultadoRepository(emptyMap())
        val trabajos = FakeTrabajoRepository(mapOf("dib1" to 1, "dib2" to 3))
        val useCase = ContarInspeccionesSinEnviarUseCase(FakeAuthRepository(dibujante), resultados, trabajos)

        assertEquals(SinEnviar(1, sonEntregasDeDibujo = true), useCase())
        assertEquals(listOf("dib1"), trabajos.consultados)
        assertEquals(emptyList<String>(), resultados.consultados)
    }

    @Test
    fun invoke_supervisor_noCuentaNada() = runTest {
        val resultados = FakeResultadoRepository(mapOf("sup1" to 4))
        val trabajos = FakeTrabajoRepository(mapOf("sup1" to 4))
        val useCase = ContarInspeccionesSinEnviarUseCase(FakeAuthRepository(supervisor), resultados, trabajos)

        assertEquals(0, useCase().cantidad)
    }

    @Test
    fun invoke_sinUsuarioLogueado_devuelveCeroSinConsultar() = runTest {
        val resultados = FakeResultadoRepository(mapOf("insp1" to 2))
        val trabajos = FakeTrabajoRepository(mapOf("dib1" to 1))
        val useCase = ContarInspeccionesSinEnviarUseCase(FakeAuthRepository(null), resultados, trabajos)

        assertEquals(0, useCase().cantidad)
        assertEquals(emptyList<String>(), resultados.consultados)
        assertEquals(emptyList<String>(), trabajos.consultados)
    }
}
