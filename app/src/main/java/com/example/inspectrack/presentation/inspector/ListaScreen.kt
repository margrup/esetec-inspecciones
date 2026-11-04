package com.example.inspectrack.presentation.inspector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.components.ConnectivityBanner
import com.example.inspectrack.presentation.components.InspectorBottomBar
import com.example.inspectrack.presentation.components.SeccionInspector
import com.example.inspectrack.presentation.components.JobCard
import com.example.inspectrack.presentation.components.SkeletonCard
import com.example.inspectrack.presentation.components.StateMessage
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue
import java.time.Instant

@Composable
fun ListaScreen(
    viewModel: ListaViewModel,
    onTrabajoClick: (String) -> Unit,
    onPerfilClick: () -> Unit,
    onMapaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()
    val tabSeleccionada by viewModel.tabSeleccionada.collectAsState()
    val cantidadPendientes by viewModel.cantidadPendientes.collectAsState()
    val ultimaActualizacion by viewModel.ultimaActualizacion.collectAsState()

    ListaContent(
        uiState = uiState,
        sinConexion = sinConexion,
        tabSeleccionada = tabSeleccionada,
        cantidadPendientes = cantidadPendientes,
        ultimaActualizacion = ultimaActualizacion,
        onTabSelected = viewModel::seleccionarTab,
        onTrabajoClick = onTrabajoClick,
        onPerfilClick = onPerfilClick,
        onReintentar = viewModel::reintentar,
        onMapaClick = onMapaClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaContent(
    uiState: UiState<List<ItemLista>>,
    sinConexion: Boolean,
    tabSeleccionada: Int,
    cantidadPendientes: Int,
    ultimaActualizacion: String?,
    onTabSelected: (Int) -> Unit,
    onTrabajoClick: (String) -> Unit,
    onPerfilClick: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier,
    onMapaClick: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            InspectorBottomBar(
                seccionActual = SeccionInspector.LISTA,
                onListaClick = {},
                onMapaClick = onMapaClick
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mis trabajos",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onPerfilClick) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Perfil de usuario",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tabs Pendientes y Completados
            PrimaryTabRow(
                selectedTabIndex = tabSeleccionada,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = tabSeleccionada == 0,
                    onClick = { onTabSelected(0) },
                    text = {
                        Text(
                            text = "Pendientes · $cantidadPendientes",
                            fontWeight = if (tabSeleccionada == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
                Tab(
                    selected = tabSeleccionada == 1,
                    onClick = { onTabSelected(1) },
                    text = {
                        Text(
                            text = "Completados",
                            fontWeight = if (tabSeleccionada == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }

            // Banner de Sin Conexión y Hora de Actualización
            if (sinConexion) {
                ConnectivityBanner()
            }

            // Subcabecera
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (sinConexion && (ultimaActualizacion != null)) {
                    Text(
                        text = "Actualizado por última vez: $ultimaActualizacion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = if (tabSeleccionada == 0) "Ordenados por vencimiento" else "Ordenados por fecha de inspección",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Contenido según UiState
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (uiState) {
                    is UiState.Loading -> {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SkeletonCard()
                            SkeletonCard()
                            SkeletonCard()
                        }
                    }

                    is UiState.Empty -> {
                        val (tituloVacio, textoVacio) = if (tabSeleccionada == 0) {
                            "No tenés trabajos pendientes" to
                                "Cuando tu supervisor te asigne uno, va a aparecer acá y te llega una notificación."
                        } else {
                            "No tenés trabajos completados" to
                                "Todavía no completaste ninguna inspección. Cuando registres un resultado, el trabajo va a aparecer acá."
                        }
                        StateMessage(
                            icono = Icons.Default.Inbox,
                            titulo = tituloVacio,
                            texto = textoVacio
                        )
                    }

                    is UiState.Error -> {
                        if (uiState.tipo == ErrorTipo.PRIMER_INGRESO_SIN_CONEXION) {
                            StateMessage(
                                icono = Icons.Default.WifiOff,
                                titulo = "Primer ingreso sin conexión",
                                texto = "Necesitás conexión a Internet para cargar tus asignaciones por primera vez.",
                                botonTexto = "Reintentar conexión",
                                onClick = onReintentar
                            )
                        } else {
                            StateMessage(
                                icono = Icons.Default.ErrorOutline,
                                titulo = "Error al cargar datos",
                                texto = uiState.mensaje,
                                botonTexto = "Reintentar",
                                onClick = onReintentar
                            )
                        }
                    }

                    is UiState.Content -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.data,
                                key = { it.trabajo.id }
                            ) { item ->
                                JobCard(
                                    trabajo = item.trabajo,
                                    resultado = item.resultado,
                                    onClick = { onTrabajoClick(item.trabajo.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// PREVIEWS

@Preview(showBackground = true)
@Composable
fun ListaScreenLoadingPreview() {
    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Loading,
            sinConexion = false,
            tabSeleccionada = 0,
            cantidadPendientes = 0,
            ultimaActualizacion = null,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListaScreenEmptyPreview() {
    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Empty,
            sinConexion = false,
            tabSeleccionada = 0,
            cantidadPendientes = 0,
            ultimaActualizacion = null,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListaScreenContentPreview() {
    val trabajosEjemplo = listOf(
        Trabajo(
            id = "1",
            nroPit = "2600035871",
            pitOrigen = null,
            servicio = "Electricidad",
            tipoPedido = "Acometida",
            direccion = "Av. Rivadavia 6120",
            entreCalles = "Carabobo y Puan",
            partido = "CABA",
            cliente = "Carlos Rodríguez",
            nroCliente = "10203",
            telefonos = listOf("1144556677"),
            representanteTecnico = "Ing. Rossi",
            vencimiento = Instant.now().minusSeconds(86400),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = -34.6245,
            longitud = -58.4521
        ),
        Trabajo(
            id = "2",
            nroPit = "2600035902",
            pitOrigen = "2600034871",
            servicio = "Gabinete de Medición",
            tipoPedido = "Re-inspección",
            direccion = "Alberdi 1450",
            entreCalles = "Pueyrredón y Picheuta",
            partido = "CABA",
            cliente = "Empresa S.A.",
            nroCliente = "40506",
            telefonos = emptyList(),
            representanteTecnico = null,
            vencimiento = Instant.now().plusSeconds(18000),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = null,
            longitud = null
        )
    )

    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Content(trabajosEjemplo.map { ItemLista(trabajo = it) }),
            sinConexion = false,
            tabSeleccionada = 0,
            cantidadPendientes = 2,
            ultimaActualizacion = "14:30",
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListaScreenCompletadosPreview() {
    fun completado(id: String, direccion: String) = Trabajo(
        id = id,
        nroPit = "26000348$id",
        pitOrigen = null,
        servicio = "Electricidad",
        tipoPedido = "Inspección",
        direccion = direccion,
        entreCalles = null,
        partido = "CABA",
        cliente = null,
        nroCliente = null,
        telefonos = emptyList(),
        representanteTecnico = null,
        vencimiento = Instant.now().minusSeconds(86400 * 3),
        estado = EstadoTrabajo.COMPLETADO,
        inspectorId = "insp1",
        latitud = null,
        longitud = null
    )
    fun resultado(id: String, veredicto: Veredicto, sync: SyncEstado) = Resultado(
        trabajoId = id,
        inspectorId = "insp1",
        veredicto = veredicto,
        observaciones = "",
        fecha = Instant.now(),
        sync = sync,
        fotos = emptyList()
    )

    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Content(
                listOf(
                    ItemLista(completado("71", "Av. Rivadavia 6120"), resultado("71", Veredicto.APROBADO, SyncEstado.PENDIENTE)),
                    ItemLista(completado("72", "Alberdi 1450"), resultado("72", Veredicto.RECHAZADO, SyncEstado.SINCRONIZADO))
                )
            ),
            sinConexion = false,
            tabSeleccionada = 1,
            cantidadPendientes = 4,
            ultimaActualizacion = null,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListaScreenContentOfflinePreview() {
    val trabajosEjemplo = listOf(
        Trabajo(
            id = "1",
            nroPit = "2600035871",
            pitOrigen = null,
            servicio = "Electricidad",
            tipoPedido = "Acometida",
            direccion = "Av. Rivadavia 6120",
            entreCalles = null,
            partido = "CABA",
            cliente = null,
            nroCliente = null,
            telefonos = emptyList(),
            representanteTecnico = null,
            vencimiento = Instant.now().minusSeconds(86400),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = "insp1",
            latitud = null,
            longitud = null
        )
    )

    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Content(trabajosEjemplo.map { ItemLista(trabajo = it) }),
            sinConexion = true,
            tabSeleccionada = 0,
            cantidadPendientes = 1,
            ultimaActualizacion = "14:30",
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListaScreenErrorGenericoPreview() {
    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Error("No se pudo obtener la información del servidor."),
            sinConexion = false,
            tabSeleccionada = 0,
            cantidadPendientes = 0,
            ultimaActualizacion = null,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListaScreenPrimerIngresoSinConexionPreview() {
    InspecTrackTheme {
        ListaContent(
            uiState = UiState.Error(
                mensaje = "Necesitás conexión la primera vez",
                tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION
            ),
            sinConexion = true,
            tabSeleccionada = 0,
            cantidadPendientes = 0,
            ultimaActualizacion = null,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {},
            onReintentar = {}
        )
    }
}
