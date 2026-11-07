package com.example.inspectrack.presentation.dibujante

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.components.StateMessage
import com.example.inspectrack.presentation.theme.PrimaryBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DibujanteDetalleScreen(
    viewModel: DibujanteDetalleViewModel,
    onVolver: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val finalizando by viewModel.finalizando.collectAsState()
    var archivoSeleccionadoUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        archivoSeleccionadoUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Trabajo") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (val state = uiState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> {
                    StateMessage(
                        icono = Icons.Default.ErrorOutline,
                        titulo = "Error",
                        texto = state.mensaje
                    )
                }
                is UiState.Empty -> {}
                is UiState.Content -> {
                    val trabajo = state.data
                    Text(text = trabajo.direccion, style = MaterialTheme.typography.titleLarge)
                    Text(text = "Servicio: ${trabajo.servicio}", modifier = Modifier.padding(top = 8.dp))
                    Text(text = "PIT: ${trabajo.nroPit}", modifier = Modifier.padding(top = 8.dp))

                    if (trabajo.estado == EstadoTrabajo.ASIGNADO_DIBUJANTE) {
                        if (archivoSeleccionadoUri == null) {
                            Button(
                                onClick = { filePickerLauncher.launch("*/*") },
                                modifier = Modifier.padding(top = 32.dp).fillMaxWidth()
                            ) {
                                Text("Adjuntar Dibujo (CAD/PDF/ZIP)")
                            }
                        } else {
                            Text(
                                text = "Archivo seleccionado listo para subir.",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 16.dp)
                            )
                            Button(
                                onClick = { viewModel.finalizarDibujo(archivoSeleccionadoUri.toString()) },
                                enabled = !finalizando,
                                modifier = Modifier.padding(top = 16.dp).fillMaxWidth()
                            ) {
                                Text(if (finalizando) "Subiendo y Guardando..." else "Subir Archivo y Finalizar")
                            }
                            Button(
                                onClick = { archivoSeleccionadoUri = null },
                                enabled = !finalizando,
                                modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                )
                            ) {
                                Text("Cambiar Archivo")
                            }
                        }
                    } else if (trabajo.estado == EstadoTrabajo.REVISADO_DIBUJANTE) {
                        Text(
                            text = "Trabajo finalizado y enviado.\nAguardando cierre por parte del supervisor.",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp)
                        )
                    } else {
                        Text(
                            text = "ESTADO: ${trabajo.estado.name}",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 32.dp)
                        )
                    }
                }
            }
        }
    }
}
