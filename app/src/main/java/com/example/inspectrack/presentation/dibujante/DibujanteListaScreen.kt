package com.example.inspectrack.presentation.dibujante

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.urgencia
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.components.ConnectivityBanner
import com.example.inspectrack.presentation.components.SkeletonCard
import com.example.inspectrack.presentation.components.StateMessage
import com.example.inspectrack.presentation.components.UrgencyChip
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DibujanteListaScreen(
    viewModel: DibujanteListaViewModel,
    onTrabajoClick: (String) -> Unit,
    onPerfilClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tab by viewModel.tab.collectAsState()
    val cantidadParaDibujar by viewModel.cantidadParaDibujar.collectAsState()
    val nombre by viewModel.nombre.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()

    DibujanteListaContent(
        uiState = uiState,
        tab = tab,
        cantidadParaDibujar = cantidadParaDibujar,
        nombre = nombre,
        sinConexion = sinConexion,
        onTabSelected = viewModel::seleccionarTab,
        onTrabajoClick = onTrabajoClick,
        onPerfilClick = onPerfilClick,
        onReintentar = viewModel::reintentar,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DibujanteListaContent(
    uiState: UiState<List<Trabajo>>,
    tab: TabDibujante,
    cantidadParaDibujar: Int,
    nombre: String,
    sinConexion: Boolean,
    onTabSelected: (TabDibujante) -> Unit,
    onTrabajoClick: (String) -> Unit,
    onPerfilClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReintentar: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mis dibujos",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (nombre.isNotBlank()) {
                            Text(
                                text = "$nombre · Dibujante",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onPerfilClick) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Cerrar sesión",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryBlue)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = tab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = tab == TabDibujante.PARA_DIBUJAR,
                    onClick = { onTabSelected(TabDibujante.PARA_DIBUJAR) },
                    text = {
                        Text(
                            text = "Para dibujar · $cantidadParaDibujar",
                            fontWeight = if (tab == TabDibujante.PARA_DIBUJAR) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
                Tab(
                    selected = tab == TabDibujante.ENTREGADOS,
                    onClick = { onTabSelected(TabDibujante.ENTREGADOS) },
                    text = {
                        Text(
                            text = "Entregados",
                            fontWeight = if (tab == TabDibujante.ENTREGADOS) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }

            if (sinConexion) {
                ConnectivityBanner()
            }

            Text(
                text = if (tab == TabDibujante.PARA_DIBUJAR) "Ordenados por vencimiento" else "Último entregado primero",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (uiState) {
                    is UiState.Loading -> Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SkeletonCard()
                        SkeletonCard()
                    }

                    is UiState.Empty -> {
                        val (titulo, texto) = if (tab == TabDibujante.PARA_DIBUJAR) {
                            "No tenés dibujos pendientes" to
                                "Cuando el supervisor te derive una inspección aprobada, va a aparecer acá."
                        } else {
                            "Todavía no entregaste dibujos" to
                                "Los trabajos que marques como entregados van a aparecer acá."
                        }
                        StateMessage(icono = Icons.Default.Inbox, titulo = titulo, texto = texto)
                    }

                    is UiState.Error -> StateMessage(
                        icono = Icons.Default.ErrorOutline,
                        titulo = "Error al cargar tus dibujos",
                        texto = uiState.mensaje,
                        botonTexto = "Reintentar",
                        onClick = onReintentar
                    )

                    is UiState.Content -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = uiState.data, key = { it.id }) { trabajo ->
                            DibujoCard(trabajo = trabajo, onClick = { onTrabajoClick(trabajo.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DibujoCard(trabajo: Trabajo, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = trabajo.direccion,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (trabajo.estado == EstadoTrabajo.EN_DIBUJO) {
                    UrgencyChip(urgencia = trabajo.urgencia(Instant.now()), vencimiento = trabajo.vencimiento)
                } else {
                    Text(
                        text = "Entregado",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = StatusEnPlazoGreen
                    )
                }
            }
            Text(
                text = "PIT ${trabajo.nroPit} · ${trabajo.servicio}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            trabajo.cliente?.let {
                Text(text = "Cliente: $it", style = MaterialTheme.typography.bodySmall)
            }
            val fecha = if (trabajo.estado == EstadoTrabajo.EN_DIBUJO) {
                trabajo.fechaDerivacion?.let { "Derivado el ${FORMATO_FECHA.format(it)}" }
            } else {
                trabajo.fechaEntregaDibujo?.let { "Entregado el ${FORMATO_FECHA.format(it)}" }
            }
            fecha?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val FORMATO_FECHA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

// PREVIEWS

private fun trabajoPreview(estado: EstadoTrabajo) = Trabajo(
    id = "demo-7",
    nroPit = "2600032200",
    pitOrigen = null,
    servicio = "Medidor Monofásico",
    tipoPedido = "Conexión Nueva",
    direccion = "Av. Directorio 2100",
    entreCalles = "Lacarra y Mariano Acosta",
    partido = "CABA",
    cliente = "Lucía Fernández",
    nroCliente = "CLI-22334",
    telefonos = listOf("1155667788"),
    representanteTecnico = null,
    vencimiento = Instant.now().plusSeconds(86400),
    estado = estado,
    inspectorId = "insp1",
    latitud = null,
    longitud = null,
    dibujanteId = "dib1",
    dibujanteNombre = "Carlos Ruiz",
    fechaDerivacion = Instant.now().minusSeconds(86400),
    fechaEntregaDibujo = if (estado == EstadoTrabajo.DIBUJO_ENTREGADO) Instant.now() else null
)

@Preview(showBackground = true, name = "Dibujante - Para dibujar")
@Composable
fun DibujanteListaParaDibujarPreview() {
    InspecTrackTheme {
        DibujanteListaContent(
            uiState = UiState.Content(listOf(trabajoPreview(EstadoTrabajo.EN_DIBUJO))),
            tab = TabDibujante.PARA_DIBUJAR,
            cantidadParaDibujar = 1,
            nombre = "Carlos Ruiz",
            sinConexion = false,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Dibujante - Entregados vacío")
@Composable
fun DibujanteListaVaciaPreview() {
    InspecTrackTheme {
        DibujanteListaContent(
            uiState = UiState.Empty,
            tab = TabDibujante.ENTREGADOS,
            cantidadParaDibujar = 0,
            nombre = "Carlos Ruiz",
            sinConexion = true,
            onTabSelected = {},
            onTrabajoClick = {},
            onPerfilClick = {}
        )
    }
}
