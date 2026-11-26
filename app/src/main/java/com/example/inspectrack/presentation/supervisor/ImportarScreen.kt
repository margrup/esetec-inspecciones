package com.example.inspectrack.presentation.supervisor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.BuildConfig
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.presentation.components.ConnectivityBanner
import com.example.inspectrack.presentation.components.PrimaryBottomButton
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue
import com.example.inspectrack.presentation.theme.StatusEnPlazoContainer
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVenceProntoAmber
import com.example.inspectrack.presentation.theme.StatusVenceProntoContainer
import java.time.Instant

/** .docx de ejemplo en src/main/assets que usa el botón "Usar SEGEN de ejemplo" (solo debug). */
private const val ARCHIVO_SEGEN_EJEMPLO = "segen_ejemplo.docx"

@Composable
fun ImportarScreen(
    viewModel: ImportarViewModel,
    onBackClick: () -> Unit,
    onVerPanelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val step by viewModel.step.collectAsState()
    val segenLeido by viewModel.segenLeido.collectAsState()
    val inspectorSeleccionado by viewModel.inspectorSeleccionado.collectAsState()
    val listaInspectores by viewModel.listaInspectores.collectAsState()
    val trabajoAsignado by viewModel.trabajoAsignado.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()
    val campoTelefono by viewModel.campoTelefonoCompletado.collectAsState()

    val context = LocalContext.current
    val docxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: byteArrayOf()
            viewModel.procesarArchivo(bytes)
        }
    }

    ImportarContent(
        step = step,
        segenLeido = segenLeido,
        inspectorSeleccionado = inspectorSeleccionado,
        listaInspectores = listaInspectores,
        trabajoAsignado = trabajoAsignado,
        sinConexion = sinConexion,
        campoTelefono = campoTelefono,
        onCampoTelefonoChange = { viewModel.campoTelefonoCompletado.value = it },
        onElegirArchivo = { docxLauncher.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "*/*")) },
        onUsarSegenEjemplo = if (BuildConfig.DEBUG) {
            {
                // Solo en debug: lee el .docx de ejemplo empaquetado en assets, sin pasar por el selector.
                val bytes = runCatching {
                    context.assets.open(ARCHIVO_SEGEN_EJEMPLO).use { it.readBytes() }
                }.getOrDefault(byteArrayOf())
                viewModel.procesarArchivo(bytes)
            }
        } else null,
        // Solo en debug: fuerza la pantalla de archivo inválido.
        onSimularArchivoInvalido = if (BuildConfig.DEBUG) {
            { viewModel.procesarArchivo(byteArrayOf()) }
        } else null,
        onSeleccionarInspector = viewModel::seleccionarInspector,
        onAsignarTrabajo = viewModel::asignarTrabajo,
        onImportarOtro = viewModel::importarOtro,
        onCargarAMano = viewModel::cargarAMano,
        onBackClick = onBackClick,
        onVerPanelClick = onVerPanelClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportarContent(
    step: PasoImportacion,
    segenLeido: SegenLeido?,
    inspectorSeleccionado: String?,
    listaInspectores: List<Pair<String, String>>,
    trabajoAsignado: Trabajo?,
    sinConexion: Boolean,
    campoTelefono: String,
    onCampoTelefonoChange: (String) -> Unit,
    onElegirArchivo: () -> Unit,
    onSimularArchivoInvalido: (() -> Unit)?,
    onSeleccionarInspector: (String) -> Unit,
    onUsarSegenEjemplo: (() -> Unit)? = null,
    onAsignarTrabajo: () -> Unit,
    onImportarOtro: () -> Unit,
    onCargarAMano: () -> Unit,
    onBackClick: () -> Unit,
    onVerPanelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Importar SEGEN",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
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
            if (sinConexion) {
                ConnectivityBanner()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (step) {
                    PasoImportacion.SELECCIONAR_ARCHIVO -> {
                        SeleccionarArchivoPaso(
                            onElegirArchivo = onElegirArchivo,
                            onUsarSegenEjemplo = onUsarSegenEjemplo,
                            onSimularArchivoInvalido = onSimularArchivoInvalido
                        )
                    }

                    PasoImportacion.LEYENDO -> {
                        LeyendoPaso()
                    }

                    PasoImportacion.REVISAR_DATOS -> {
                        if (segenLeido != null) {
                            RevisarDatosPaso(
                                segenLeido = segenLeido,
                                inspectorSeleccionado = inspectorSeleccionado,
                                listaInspectores = listaInspectores,
                                campoTelefono = campoTelefono,
                                onCampoTelefonoChange = onCampoTelefonoChange,
                                onSeleccionarInspector = onSeleccionarInspector,
                                onAsignarTrabajo = onAsignarTrabajo
                            )
                        }
                    }

                    PasoImportacion.EXACTO_ASIGNADO -> {
                        TrabajoAsignadoPaso(
                            trabajo = trabajoAsignado,
                            listaInspectores = listaInspectores,
                            onImportarOtro = onImportarOtro,
                            onVerPanelClick = onVerPanelClick
                        )
                    }

                    PasoImportacion.ERROR_ARCHIVO_INVALIDO -> {
                        ArchivoInvalidoPaso(
                            onElegirOtroArchivo = onElegirArchivo,
                            onCargarAMano = onCargarAMano
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeleccionarArchivoPaso(
    onElegirArchivo: () -> Unit,
    onUsarSegenEjemplo: (() -> Unit)?,
    onSimularArchivoInvalido: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FileUpload,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Importar archivo de inspección SEGEN",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Seleccioná un documento .docx para extraer automáticamente los datos del trabajo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        PrimaryBottomButton(
            texto = "Elegir archivo .docx",
            onClick = onElegirArchivo
        )

        if (onUsarSegenEjemplo != null) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onUsarSegenEjemplo,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Usar SEGEN de ejemplo")
            }
        }

        if (onSimularArchivoInvalido != null) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onSimularArchivoInvalido,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Simular Inválido")
            }
        }
    }
}

@Composable
private fun LeyendoPaso() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(56.dp),
            color = PrimaryBlue,
            strokeWidth = 4.dp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Leyendo el SEGEN...",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Procesando la estructura del documento .docx",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RevisarDatosPaso(
    segenLeido: SegenLeido,
    inspectorSeleccionado: String?,
    listaInspectores: List<Pair<String, String>>,
    campoTelefono: String,
    onCampoTelefonoChange: (String) -> Unit,
    onSeleccionarInspector: (String) -> Unit,
    onAsignarTrabajo: () -> Unit
) {
    val totalCampos = 10
    val camposFaltantesCount = segenLeido.camposNoLeidos.size
    val camposLeidosCount = totalCampos - camposFaltantesCount

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Área scrolleable de los campos del SEGEN y la selección de inspector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "$camposLeidosCount de $totalCampos campos leídos",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryBlue
            )

            CampoItemRow(label = "Dirección", valor = segenLeido.direccion, leido = !segenLeido.camposNoLeidos.contains("direccion"))
            EstadoUbicacionRow(ubicada = segenLeido.latitud != null && segenLeido.longitud != null)
            CampoItemRow(label = "PIT", valor = segenLeido.nroPit, leido = !segenLeido.camposNoLeidos.contains("nroPit"))
            CampoItemRow(label = "Servicio", valor = segenLeido.servicio, leido = !segenLeido.camposNoLeidos.contains("servicio"))
            CampoItemRow(label = "Tipo de pedido", valor = segenLeido.tipoPedido, leido = !segenLeido.camposNoLeidos.contains("tipoPedido"))
            CampoItemRow(label = "Cliente", valor = segenLeido.cliente, leido = !segenLeido.camposNoLeidos.contains("cliente"))
            CampoItemRow(label = "Nº de cliente", valor = segenLeido.nroCliente, leido = !segenLeido.camposNoLeidos.contains("nroCliente"))

            val telefonoLeido = !segenLeido.camposNoLeidos.contains("telefonos") && !segenLeido.telefonos.isNullOrEmpty()
            if (telefonoLeido) {
                CampoItemRow(label = "Teléfono", valor = segenLeido.telefonos.joinToString(", "), leido = true)
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StatusVenceProntoContainer),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusVenceProntoAmber)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Teléfono del cliente",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = StatusVenceProntoAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "No se pudo leer · completalo a mano",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusVenceProntoAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = campoTelefono,
                            onValueChange = onCampoTelefonoChange,
                            label = { Text("Teléfono de contacto") },
                            placeholder = { Text("Ej. 1144556677") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            CampoItemRow(label = "Representante técnico", valor = segenLeido.representanteTecnico, leido = !segenLeido.camposNoLeidos.contains("representanteTecnico"))
            CampoItemRow(label = "Partido / CABA", valor = segenLeido.partido, leido = !segenLeido.camposNoLeidos.contains("partido"))
        }

        // Fijo abajo (no se va con el scroll): el selector "Asignar a" y, justo debajo, el botón.
        HorizontalDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Asignar a",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            var dropdownExpanded by remember { mutableStateOf(false) }
            val nombreInspectorActual = listaInspectores.find { it.first == inspectorSeleccionado }?.second ?: "Seleccionar inspector"

            Box {
                OutlinedButton(
                    onClick = { dropdownExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(text = nombreInspectorActual)
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    listaInspectores.forEach { (id, nombre) ->
                        DropdownMenuItem(
                            text = { Text(nombre) },
                            onClick = {
                                onSeleccionarInspector(id)
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            PrimaryBottomButton(
                texto = "Asignar trabajo",
                enabled = inspectorSeleccionado != null,
                onClick = onAsignarTrabajo
            )
        }
    }
}

/** Resultado de geocodificar la dirección del SEGEN. Si no se ubicó, se puede asignar igual. */
@Composable
private fun EstadoUbicacionRow(ubicada: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (ubicada) StatusEnPlazoContainer else StatusVenceProntoContainer,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = if (ubicada) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (ubicada) StatusEnPlazoGreen else StatusVenceProntoAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = if (ubicada) "Ubicación encontrada" else "No se pudo ubicar la dirección",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (ubicada) StatusEnPlazoGreen else StatusVenceProntoAmber
            )
            if (!ubicada) {
                Text(
                    text = "Podés asignarlo igual: no va a aparecer en el mapa del inspector.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CampoItemRow(
    label: String,
    valor: String?,
    leido: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (leido) MaterialTheme.colorScheme.surface else StatusVenceProntoContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = valor ?: "-",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (leido) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(StatusEnPlazoContainer, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = StatusEnPlazoGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Leído",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEnPlazoGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TrabajoAsignadoPaso(
    trabajo: Trabajo?,
    listaInspectores: List<Pair<String, String>>,
    onImportarOtro: () -> Unit,
    onVerPanelClick: () -> Unit
) {
    val inspectorNombre = listaInspectores.find { it.first == trabajo?.inspectorId }?.second ?: "Inspector"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(StatusEnPlazoContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusEnPlazoGreen,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Trabajo asignado a $inspectorNombre",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (trabajo != null) {
            Text(
                text = "PIT ${trabajo.nroPit} · ${trabajo.direccion}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(36.dp))

        PrimaryBottomButton(
            texto = "Ver panel",
            onClick = onVerPanelClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onImportarOtro,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Text("Importar otro SEGEN")
        }
    }
}

@Composable
private fun ArchivoInvalidoPaso(
    onElegirOtroArchivo: () -> Unit,
    onCargarAMano: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(StatusVenceProntoContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = StatusVenceProntoAmber,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "No pudimos leer este archivo",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "El archivo seleccionado no corresponde a un documento .docx de SEGEN válido o la estructura no es compatible.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

        Button(
            onClick = onElegirOtroArchivo,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Text("Elegir otro archivo")
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onCargarAMano,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Text("Cargar a mano")
        }
    }
}

// PREVIEWS

@Preview(showBackground = true)
@Composable
fun ImportarScreenSeleccionarArchivoPreview() {
    InspecTrackTheme {
        ImportarContent(
            step = PasoImportacion.SELECCIONAR_ARCHIVO,
            segenLeido = null,
            inspectorSeleccionado = null,
            listaInspectores = emptyList(),
            trabajoAsignado = null,
            sinConexion = false,
            campoTelefono = "",
            onCampoTelefonoChange = {},
            onElegirArchivo = {},
            onSimularArchivoInvalido = {},
            onSeleccionarInspector = {},
            onAsignarTrabajo = {},
            onImportarOtro = {},
            onCargarAMano = {},
            onBackClick = {},
            onVerPanelClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ImportarScreenLeyendoPreview() {
    InspecTrackTheme {
        ImportarContent(
            step = PasoImportacion.LEYENDO,
            segenLeido = null,
            inspectorSeleccionado = null,
            listaInspectores = emptyList(),
            trabajoAsignado = null,
            sinConexion = false,
            campoTelefono = "",
            onCampoTelefonoChange = {},
            onElegirArchivo = {},
            onSimularArchivoInvalido = {},
            onSeleccionarInspector = {},
            onAsignarTrabajo = {},
            onImportarOtro = {},
            onCargarAMano = {},
            onBackClick = {},
            onVerPanelClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ImportarScreenRevisarDatosPreview() {
    val segen = SegenLeido(
        id = "1",
        nroPit = "2600037890",
        pitOrigen = null,
        servicio = "Acometida Industrial",
        tipoPedido = "Medición Especial",
        direccion = "Av. Santa Fe 3200",
        entreCalles = "Billinghurst y Coronel Díaz",
        partido = "CABA",
        cliente = "Fábrica de Insumos S.R.L.",
        nroCliente = "CLI-55443",
        telefonos = null,
        representanteTecnico = "Ing. Mario Rossi",
        vencimiento = Instant.now(),
        camposNoLeidos = setOf("telefonos")
    )

    InspecTrackTheme {
        ImportarContent(
            step = PasoImportacion.REVISAR_DATOS,
            segenLeido = segen,
            inspectorSeleccionado = "insp1",
            listaInspectores = listOf("insp1" to "Juan Pérez"),
            trabajoAsignado = null,
            sinConexion = false,
            campoTelefono = "",
            onCampoTelefonoChange = {},
            onElegirArchivo = {},
            onSimularArchivoInvalido = {},
            onSeleccionarInspector = {},
            onAsignarTrabajo = {},
            onImportarOtro = {},
            onCargarAMano = {},
            onBackClick = {},
            onVerPanelClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ImportarScreenTrabajoAsignadoPreview() {
    val trabajo = Trabajo(
        id = "1",
        nroPit = "2600037890",
        pitOrigen = null,
        servicio = "Acometida Industrial",
        tipoPedido = "Medición Especial",
        direccion = "Av. Santa Fe 3200",
        entreCalles = null,
        partido = "CABA",
        cliente = "Fábrica de Insumos S.R.L.",
        nroCliente = "CLI-55443",
        telefonos = listOf("1144556677"),
        representanteTecnico = null,
        vencimiento = Instant.now(),
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp1",
        latitud = null,
        longitud = null
    )

    InspecTrackTheme {
        ImportarContent(
            step = PasoImportacion.EXACTO_ASIGNADO,
            segenLeido = null,
            inspectorSeleccionado = "insp1",
            listaInspectores = listOf("insp1" to "Juan Pérez"),
            trabajoAsignado = trabajo,
            sinConexion = false,
            campoTelefono = "",
            onCampoTelefonoChange = {},
            onElegirArchivo = {},
            onSimularArchivoInvalido = {},
            onSeleccionarInspector = {},
            onAsignarTrabajo = {},
            onImportarOtro = {},
            onCargarAMano = {},
            onBackClick = {},
            onVerPanelClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ImportarScreenArchivoInvalidoPreview() {
    InspecTrackTheme {
        ImportarContent(
            step = PasoImportacion.ERROR_ARCHIVO_INVALIDO,
            segenLeido = null,
            inspectorSeleccionado = null,
            listaInspectores = emptyList(),
            trabajoAsignado = null,
            sinConexion = false,
            campoTelefono = "",
            onCampoTelefonoChange = {},
            onElegirArchivo = {},
            onSimularArchivoInvalido = {},
            onSeleccionarInspector = {},
            onAsignarTrabajo = {},
            onImportarOtro = {},
            onCargarAMano = {},
            onBackClick = {},
            onVerPanelClick = {}
        )
    }
}
