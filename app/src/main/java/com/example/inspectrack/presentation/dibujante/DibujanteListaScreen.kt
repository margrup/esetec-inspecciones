package com.example.inspectrack.presentation.dibujante

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.unit.dp
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.components.StateMessage
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import com.example.inspectrack.presentation.theme.StatusVenceProntoAmber
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVencidoRed
import com.example.inspectrack.presentation.theme.PrimaryBlue
import com.example.inspectrack.domain.model.EstadoTrabajo
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DibujanteListaScreen(
    viewModel: DibujanteListaViewModel,
    onTrabajoSeleccionado: (String) -> Unit,
    onPerfilClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val tabSeleccionada by viewModel.tabSeleccionada.collectAsState()
    val cantidadPendientes by viewModel.cantidadPendientes.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()
    val nombreUsuario by viewModel.nombreUsuario.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(nombreUsuario)
                        Text(
                            text = "· DIBUJANTE",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onPerfilClick) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Perfil de usuario",
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (sinConexion) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(text = "Sin conexión", color = MaterialTheme.colorScheme.error)
                }
            }

            PrimaryTabRow(
                selectedTabIndex = tabSeleccionada,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = tabSeleccionada == 0,
                    onClick = { viewModel.seleccionarTab(0) },
                    text = { 
                        Text(
                            text = "Para Dibujar · $cantidadPendientes",
                            fontWeight = if (tabSeleccionada == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
                Tab(
                    selected = tabSeleccionada == 1,
                    onClick = { viewModel.seleccionarTab(1) },
                    text = { 
                        Text(
                            text = "Finalizados",
                            fontWeight = if (tabSeleccionada == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }

            when (val state = uiState) {
                is UiState.Loading -> {}
                is UiState.Empty -> {
                    val texto = if (tabSeleccionada == 0) "No tenés trabajos pendientes" else "No tenés trabajos finalizados"
                    StateMessage(icono = Icons.Default.CheckCircle, titulo = "¡Al día!", texto = texto)
                }
                is UiState.Error -> {
                    StateMessage(icono = Icons.Default.ErrorOutline, titulo = "Error al cargar la lista", texto = state.mensaje, botonTexto = "Reintentar", onClick = viewModel::cargarTrabajos)
                }
                is UiState.Content -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = state.data,
                            key = { it.trabajo.id }
                        ) { item ->
                            CardTrabajoDibujante(item = item) { onTrabajoSeleccionado(item.trabajo.id) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardTrabajoDibujante(item: ItemListaDibujante, onClick: () -> Unit) {
    val trabajo = item.trabajo
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trabajo.direccion,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                val colorEstado = when(trabajo.estado) {
                    EstadoTrabajo.ASIGNADO_DIBUJANTE -> StatusVenceProntoAmber
                    EstadoTrabajo.REVISADO_DIBUJANTE -> StatusEnPlazoGreen
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                
                val textoEstado = when(trabajo.estado) {
                    EstadoTrabajo.ASIGNADO_DIBUJANTE -> "PENDIENTE"
                    EstadoTrabajo.REVISADO_DIBUJANTE -> "REVISADO"
                    else -> trabajo.estado.name.replace("_", " ")
                }
                
                Text(
                    text = textoEstado,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorEstado
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = "PIT: ${trabajo.nroPit} · ${trabajo.servicio}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Representante: ${trabajo.representanteTecnico ?: "N/A"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val formatterHora = DateTimeFormatter.ofPattern("dd/MM HH:mm")
                    .withZone(ZoneId.systemDefault())
                val horaStr = formatterHora.format(trabajo.vencimiento)

                Text(
                    text = "Vence: $horaStr hs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}