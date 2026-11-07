package com.example.inspectrack.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.inspectrack.di.AppContainer
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.presentation.ViewModelFactory
import com.example.inspectrack.presentation.arranque.ArranqueScreen
import com.example.inspectrack.presentation.arranque.ArranqueViewModel
import com.example.inspectrack.presentation.dibujante.DibujanteDetalleScreen
import com.example.inspectrack.presentation.dibujante.DibujanteListaScreen
import com.example.inspectrack.presentation.components.ConfirmarCerrarSesionDialog
import com.example.inspectrack.presentation.inspector.DetalleScreen
import com.example.inspectrack.presentation.inspector.DetalleViewModel
import com.example.inspectrack.presentation.inspector.ListaScreen
import com.example.inspectrack.presentation.inspector.ListaViewModel
import com.example.inspectrack.presentation.inspector.MapaScreen
import com.example.inspectrack.presentation.inspector.MapaViewModel
import com.example.inspectrack.presentation.inspector.RegistrarScreen
import com.example.inspectrack.presentation.inspector.RegistrarViewModel
import com.example.inspectrack.presentation.login.LoginScreen
import com.example.inspectrack.presentation.login.LoginViewModel
import com.example.inspectrack.presentation.supervisor.ImportarScreen
import com.example.inspectrack.presentation.supervisor.ImportarViewModel
import com.example.inspectrack.presentation.supervisor.PanelScreen
import com.example.inspectrack.presentation.supervisor.PanelViewModel
import kotlinx.coroutines.launch

/** Rutas de la app. Las que llevan `{trabajoId}` reciben el id del trabajo como argumento. */
object Rutas {
    const val ARRANQUE = "arranque"
    const val LOGIN = "login"
    const val LISTA = "lista"
    const val DIBUJANTE_LISTA = "dibujante_lista"
    const val DIBUJANTE_DETALLE = "dibujante_detalle"
    const val MAPA = "mapa"
    const val DETALLE = "detalle/{trabajoId}"
    const val REGISTRAR = "registrar/{trabajoId}"
    const val PANEL = "panel"
    const val IMPORTAR = "importar"

    const val ARG_TRABAJO_ID = "trabajoId"

    fun detalle(trabajoId: String) = "detalle/$trabajoId"
    fun registrar(trabajoId: String) = "registrar/$trabajoId"
}

@Composable
fun AppNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val trabajoIdArg = listOf(navArgument(Rutas.ARG_TRABAJO_ID) { type = NavType.StringType })

    // Cierra la sesión (y borra el perfil guardado) y vuelve al Login borrando todo el historial.
    val scope = rememberCoroutineScope()
    val cerrarSesionAhora: () -> Unit = {
        scope.launch {
            container.authRepository.cerrarSesion()
            navController.navigate(Rutas.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    // Antes de cerrar sesión: si quedan inspecciones sin enviar, se pide confirmación, porque sin
    // sesión no se envían. null = no hay diálogo abierto.
    var inspeccionesSinEnviar by remember { mutableStateOf<Int?>(null) }
    val cerrarSesion: () -> Unit = {
        scope.launch {
            val pendientes = container.contarInspeccionesSinEnviarUseCase()
            if (pendientes > 0) inspeccionesSinEnviar = pendientes else cerrarSesionAhora()
        }
    }

    inspeccionesSinEnviar?.let { cantidad ->
        ConfirmarCerrarSesionDialog(
            cantidad = cantidad,
            onConfirmar = {
                inspeccionesSinEnviar = null
                cerrarSesionAhora()
            },
            onCancelar = { inspeccionesSinEnviar = null }
        )
    }

    // Lista para el inspector, Panel para el supervisor. Saca del historial la pantalla anterior
    // (Arranque o Login) para que "atrás" no vuelva a ella.
    val entrarSegunRol: (Usuario, String) -> Unit = { usuario, rutaAnterior ->
        val destino = when (usuario.rol) {
            Rol.INSPECTOR -> Rutas.LISTA
            Rol.SUPERVISOR -> Rutas.PANEL
            Rol.DIBUJANTE -> Rutas.DIBUJANTE_LISTA
        }
        navController.navigate(destino) {
            popUpTo(rutaAnterior) { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Rutas.ARRANQUE,
        modifier = modifier
    ) {
        // Pantalla de carga: si quedó una sesión iniciada, saltea el Login (funciona sin conexión).
        composable(Rutas.ARRANQUE) {
            val vm: ArranqueViewModel = viewModel(
                factory = ViewModelFactory(container) { ArranqueViewModel(it.authRepository) }
            )
            ArranqueScreen(
                viewModel = vm,
                onSesionRecuperada = { usuario -> entrarSegunRol(usuario, Rutas.ARRANQUE) },
                onIrAlLogin = {
                    navController.navigate(Rutas.LOGIN) {
                        popUpTo(Rutas.ARRANQUE) { inclusive = true }
                    }
                }
            )
        }

        composable(Rutas.LOGIN) {
            val vm: LoginViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    LoginViewModel(it.authRepository, it.conectividadRepository)
                }
            )
            LoginScreen(
                viewModel = vm,
                onLoginExitoso = { usuario -> entrarSegunRol(usuario, Rutas.LOGIN) }
            )
        }

        // ---------- Inspector ----------
        composable(Rutas.LISTA) {
            val vm: ListaViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    ListaViewModel(
                        it.obtenerTrabajosPriorizadosUseCase,
                        it.obtenerTrabajosCompletadosUseCase,
                        it.authRepository,
                        it.conectividadRepository
                    )
                }
            )
            ListaScreen(
                viewModel = vm,
                onTrabajoClick = { trabajoId -> navController.navigate(Rutas.detalle(trabajoId)) },
                onPerfilClick = cerrarSesion,
                onMapaClick = {
                    navController.navigate(Rutas.MAPA) { launchSingleTop = true }
                }
            )
        }

        composable(Rutas.MAPA) {
            val vm: MapaViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    MapaViewModel(
                        it.obtenerTrabajosPriorizadosUseCase,
                        it.authRepository,
                        it.conectividadRepository
                    )
                }
            )
            MapaScreen(
                viewModel = vm,
                onVerDetalleClick = { trabajoId -> navController.navigate(Rutas.detalle(trabajoId)) },
                // Lista siempre queda debajo del Mapa en el historial, así que volver es sacar el Mapa.
                onListaClick = { navController.popBackStack(Rutas.LISTA, inclusive = false) },
                onPerfilClick = cerrarSesion
            )
        }

        composable(Rutas.DETALLE, arguments = trabajoIdArg) { entry ->
            val trabajoId = entry.arguments?.getString(Rutas.ARG_TRABAJO_ID).orEmpty()
            val vm: DetalleViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    DetalleViewModel(
                        trabajoId,
                        it.trabajoRepository,
                        it.verHistorialUseCase,
                        it.resultadoRepository,
                        it.conectividadRepository
                    )
                }
            )
            DetalleScreen(
                viewModel = vm,
                onBackClick = { navController.popBackStack() },
                onRegistrarResultadoClick = { id -> navController.navigate(Rutas.registrar(id)) }
            )
        }

        composable(Rutas.REGISTRAR, arguments = trabajoIdArg) { entry ->
            val trabajoId = entry.arguments?.getString(Rutas.ARG_TRABAJO_ID).orEmpty()
            val vm: RegistrarViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    RegistrarViewModel(
                        trabajoId,
                        it.registrarResultadoUseCase,
                        it.trabajoRepository,
                        it.authRepository,
                        it.conectividadRepository,
                        it.fotoRepository
                    )
                }
            )
            RegistrarScreen(
                viewModel = vm,
                onCerrarClick = { navController.popBackStack() },
                // Vuelve directo a la Lista, sacando Detalle y Registrar del historial.
                onVolverAMisTrabajos = { navController.popBackStack(Rutas.LISTA, inclusive = false) }
            )
        }

        // ---------- Supervisor ----------
        composable(Rutas.PANEL) {
            val vm: PanelViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    PanelViewModel(
                        it.trabajoRepository,
                        it.resultadoRepository,
                        it.authRepository,
                        it.conectividadRepository,
                        cargarDatosDemo = it.cargadorDatosDemo?.let { cargador -> cargador::cargar }
                    )
                }
            )
            PanelScreen(
                viewModel = vm,
                onPerfilClick = cerrarSesion,
                onImportarClick = { navController.navigate(Rutas.IMPORTAR) }
            )
        }

        // Dibujante
        composable(Rutas.DIBUJANTE_LISTA) {
            val vm = viewModel<com.example.inspectrack.presentation.dibujante.DibujanteListaViewModel>(
                factory = ViewModelFactory(container) {
                    com.example.inspectrack.presentation.dibujante.DibujanteListaViewModel(
                        it.authRepository,
                        it.conectividadRepository,
                        it.obtenerTrabajosDibujanteUseCase
                    )
                }
            )
            com.example.inspectrack.presentation.dibujante.DibujanteListaScreen(
                viewModel = vm,
                onTrabajoSeleccionado = { id ->
                    navController.navigate("${Rutas.DIBUJANTE_DETALLE}/$id")
                },
                onPerfilClick = cerrarSesion
            )
        }
        composable(
            route = "${Rutas.DIBUJANTE_DETALLE}/{trabajoId}",
            arguments = listOf(navArgument("trabajoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val trabajoId = backStackEntry.arguments?.getString("trabajoId").orEmpty()
            val vm = viewModel<com.example.inspectrack.presentation.dibujante.DibujanteDetalleViewModel>(
                factory = ViewModelFactory(container) {
                    com.example.inspectrack.presentation.dibujante.DibujanteDetalleViewModel(
                        trabajoId,
                        it.trabajoRepository
                    )
                }
            )
            com.example.inspectrack.presentation.dibujante.DibujanteDetalleScreen(
                viewModel = vm,
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.IMPORTAR) {
            val vm: ImportarViewModel = viewModel(
                factory = ViewModelFactory(container) {
                    ImportarViewModel(
                        it.importarSegenUseCase,
                        it.asignarTrabajoUseCase,
                        it.trabajoRepository,
                        it.authRepository,
                        it.conectividadRepository
                    )
                }
            )
            ImportarScreen(
                viewModel = vm,
                onBackClick = { navController.popBackStack() },
                onVerPanelClick = { navController.popBackStack(Rutas.PANEL, inclusive = false) }
            )
        }
    }
}
