package com.example.inspectrack.presentation.dibujante

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.usecase.cadUrlValida
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.components.ConnectivityBanner
import com.example.inspectrack.presentation.components.FotosEvidencia
import com.example.inspectrack.presentation.components.PrimaryBottomButton
import com.example.inspectrack.presentation.components.StateMessage
import com.example.inspectrack.presentation.components.VeredictoChip
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DibujanteDetalleScreen(
    viewModel: DibujanteDetalleViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val cadUrl by viewModel.cadUrl.collectAsState()
    val observacion by viewModel.observacion.collectAsState()
    val error by viewModel.error.collectAsState()
    val enviando by viewModel.enviando.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()

    DibujanteDetalleContent(
        uiState = uiState,
        cadUrl = cadUrl,
        observacion = observacion,
        error = error,
        enviando = enviando,
        sinConexion = sinConexion,
        onCadUrlChange = viewModel::onCadUrlChange,
        onObservacionChange = viewModel::onObservacionChange,
        onMarcarEntregado = viewModel::marcarEntregado,
        onReintentar = viewModel::cargar,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DibujanteDetalleContent(
    uiState: UiState<DetalleDibujante>,
    cadUrl: String,
    observacion: String,
    error: String?,
    enviando: Boolean,
    sinConexion: Boolean,
    onCadUrlChange: (String) -> Unit,
    onObservacionChange: (String) -> Unit,
    onMarcarEntregado: () -> Unit,
    onReintentar: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enDibujo = (uiState as? UiState.Content)?.data?.trabajo?.estado == EstadoTrabajo.EN_DIBUJO

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detalle del dibujo",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryBlue)
            )
        },
        bottomBar = {
            if (enDibujo) {
                Box(modifier = Modifier.padding(16.dp)) {
                    PrimaryBottomButton(
                        texto = if (enviando) "Guardando…" else "Marcar dibujo entregado",
                        enabled = !enviando && cadUrlValida(cadUrl),
                        onClick = onMarcarEntregado
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (sinConexion) ConnectivityBanner()

            when (uiState) {
                is UiState.Loading, is UiState.Empty -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                is UiState.Error -> StateMessage(
                    icono = Icons.Default.ErrorOutline,
                    titulo = "No se pudo abrir el trabajo",
                    texto = uiState.mensaje,
                    botonTexto = "Reintentar",
                    onClick = onReintentar
                )

                is UiState.Content -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val trabajo = uiState.data.trabajo
                    DatosTrabajo(trabajo)
                    ResultadoInspector(uiState.data.resultado, uiState.data.resultadoBuscado)
                    if (trabajo.estado == EstadoTrabajo.EN_DIBUJO) {
                        FormularioEntrega(
                            cadUrl = cadUrl,
                            observacion = observacion,
                            error = error,
                            sinConexion = sinConexion,
                            onCadUrlChange = onCadUrlChange,
                            onObservacionChange = onObservacionChange
                        )
                    } else {
                        EntregaRealizada(trabajo)
                    }
                }
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String?) {
    if (valor.isNullOrBlank()) return
    Row {
        Text(
            text = "$etiqueta: ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = valor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DatosTrabajo(trabajo: Trabajo) {
    Seccion(titulo = trabajo.direccion) {
        Dato("Entre calles", trabajo.entreCalles)
        Dato("Partido", trabajo.partido)
        Dato("Cliente", trabajo.cliente)
        Dato("N° de cliente", trabajo.nroCliente)
        Dato("Teléfonos", trabajo.telefonos.joinToString(" · ").ifBlank { null })
        Dato("Representante técnico", trabajo.representanteTecnico)
        Dato("Servicio", trabajo.servicio)
        Dato("Tipo de pedido", trabajo.tipoPedido)
        Dato("PIT", trabajo.nroPit)
        Dato("Vence", FORMATO_FECHA.format(trabajo.vencimiento))
    }
}

@Composable
private fun ResultadoInspector(resultado: Resultado?, buscado: Boolean) {
    Seccion(titulo = "Inspección") {
        if (resultado == null) {
            Text(
                text = if (buscado) {
                    "No se encontró el resultado del inspector."
                } else {
                    "Cargando el resultado del inspector…"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Seccion
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            VeredictoChip(veredicto = resultado.veredicto)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = FORMATO_FECHA.format(resultado.fecha),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Dato("Realizada por", resultado.inspectorNombre)
        Text(
            text = "Observaciones: ${resultado.observaciones.ifBlank { "Sin observaciones" }}",
            style = MaterialTheme.typography.bodyMedium
        )
        // Miniaturas con Coil; tocando una se ve grande.
        FotosEvidencia(fotos = resultado.fotos, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun FormularioEntrega(
    cadUrl: String,
    observacion: String,
    error: String?,
    sinConexion: Boolean,
    onCadUrlChange: (String) -> Unit,
    onObservacionChange: (String) -> Unit
) {
    val linkConError = cadUrl.isNotBlank() && !cadUrlValida(cadUrl)
    Seccion(titulo = "Entrega del dibujo") {
        OutlinedTextField(
            value = cadUrl,
            onValueChange = onCadUrlChange,
            label = { Text("Link al archivo CAD") },
            placeholder = { Text("https://…") },
            singleLine = true,
            isError = linkConError || error != null,
            supportingText = {
                Text(
                    when {
                        error != null -> error
                        linkConError -> "Tiene que empezar con https://"
                        else -> "Pegá el link compartido del archivo (Drive, OneDrive, etc.)."
                    }
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = observacion,
            onValueChange = onObservacionChange,
            label = { Text("Observación (opcional)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        if (sinConexion) {
            Text(
                text = "Sin conexión: la entrega queda guardada y se envía cuando vuelva Internet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EntregaRealizada(trabajo: Trabajo) {
    val uriHandler = LocalUriHandler.current
    Seccion(titulo = "Dibujo entregado") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = StatusEnPlazoGreen)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trabajo.fechaEntregaDibujo?.let { "Entregado el ${FORMATO_FECHA.format(it)}" } ?: "Entregado",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        trabajo.cadUrl?.let { url ->
            Text(
                text = url,
                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                color = PrimaryBlue,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { runCatching { uriHandler.openUri(url) } }
                    .padding(vertical = 4.dp)
            )
        }
        Dato("Observación", trabajo.observacionDibujo)
        Spacer(modifier = Modifier.height(4.dp))
    }
}

private val FORMATO_FECHA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

// PREVIEWS

private val trabajoPreview = Trabajo(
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
    representanteTecnico = "Ing. Sosa",
    vencimiento = Instant.now().plusSeconds(86400),
    estado = EstadoTrabajo.EN_DIBUJO,
    inspectorId = "insp1",
    latitud = null,
    longitud = null,
    dibujanteId = "dib1",
    dibujanteNombre = "Carlos Ruiz",
    fechaDerivacion = Instant.now()
)

private val resultadoPreview = Resultado(
    trabajoId = "demo-7",
    inspectorId = "insp1",
    veredicto = Veredicto.APROBADO,
    observaciones = "Instalación conforme. Tablero y puesta a tierra correctos.",
    fecha = Instant.now().minusSeconds(86400 * 2),
    sync = SyncEstado.SINCRONIZADO,
    fotos = emptyList(),
    inspectorNombre = "Juan Pérez"
)

@Preview(showBackground = true, name = "Dibujante - Detalle para entregar")
@Composable
fun DibujanteDetalleParaEntregarPreview() {
    InspecTrackTheme {
        DibujanteDetalleContent(
            uiState = UiState.Content(DetalleDibujante(trabajoPreview, resultadoPreview)),
            cadUrl = "https://drive.google.com/file/d/ejemplo",
            observacion = "",
            error = null,
            enviando = false,
            sinConexion = false,
            onCadUrlChange = {},
            onObservacionChange = {},
            onMarcarEntregado = {},
            onReintentar = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Dibujante - Detalle entregado")
@Composable
fun DibujanteDetalleEntregadoPreview() {
    InspecTrackTheme {
        DibujanteDetalleContent(
            uiState = UiState.Content(
                DetalleDibujante(
                    trabajoPreview.copy(
                        estado = EstadoTrabajo.DIBUJO_ENTREGADO,
                        cadUrl = "https://drive.google.com/file/d/ejemplo",
                        observacionDibujo = "Plano en escala 1:50.",
                        fechaEntregaDibujo = Instant.now()
                    ),
                    resultadoPreview
                )
            ),
            cadUrl = "",
            observacion = "",
            error = null,
            enviando = false,
            sinConexion = false,
            onCadUrlChange = {},
            onObservacionChange = {},
            onMarcarEntregado = {},
            onReintentar = {},
            onBackClick = {}
        )
    }
}
