package com.example.inspectrack.presentation.inspector

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Foto
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.domain.model.puedeConfirmar
import com.example.inspectrack.presentation.components.ConnectivityBanner
import com.example.inspectrack.presentation.components.PrimaryBottomButton
import com.example.inspectrack.presentation.components.SyncChip
import com.example.inspectrack.presentation.components.color
import com.example.inspectrack.presentation.components.texto
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue
import com.example.inspectrack.presentation.theme.StatusEnPlazoContainer
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVenceProntoAmber
import com.example.inspectrack.presentation.theme.StatusVenceProntoContainer
import com.example.inspectrack.presentation.theme.StatusVencidoContainer
import com.example.inspectrack.presentation.theme.StatusVencidoRed
import java.io.File
import java.time.Instant

@Composable
fun RegistrarScreen(
    viewModel: RegistrarViewModel,
    onCerrarClick: () -> Unit,
    onVolverAMisTrabajos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trabajo by viewModel.trabajo.collectAsState()
    val veredicto by viewModel.veredicto.collectAsState()
    val observaciones by viewModel.observaciones.collectAsState()
    val fotos by viewModel.fotos.collectAsState()
    val mostrarResumen by viewModel.mostrarResumen.collectAsState()
    val resultadoExitoso by viewModel.resultadoExitoso.collectAsState()
    val sinConexion by viewModel.sinConexion.collectAsState()
    val procesandoFoto by viewModel.procesandoFoto.collectAsState()
    val errorFoto by viewModel.errorFoto.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val errorEnvio by viewModel.errorEnvio.collectAsState()
    val enviadoSinConexion by viewModel.enviadoSinConexion.collectAsState()

    // Cámara del sistema: escribe la foto original en un archivo temporal de la app (nunca en la galería).
    val context = LocalContext.current
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        viewModel.fotoTomada(exito)
    }
    val sacarFoto: () -> Unit = {
        viewModel.prepararFoto()?.let { ruta ->
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(ruta))
            try {
                camara.launch(uri)
            } catch (_: ActivityNotFoundException) {
                viewModel.camaraNoDisponible()
            }
        }
    }

    RegistrarContent(
        trabajo = trabajo,
        veredicto = veredicto,
        observaciones = observaciones,
        fotos = fotos,
        mostrarResumen = mostrarResumen,
        resultadoExitoso = resultadoExitoso,
        sinConexion = sinConexion,
        onSeleccionarVeredicto = viewModel::seleccionarVeredicto,
        onActualizarObservaciones = viewModel::actualizarObservaciones,
        onAgregarFoto = sacarFoto,
        onEliminarFoto = viewModel::eliminarFoto,
        onAbrirResumen = viewModel::abrirResumen,
        onCerrarResumen = viewModel::cerrarResumen,
        onConfirmarYEnviar = viewModel::confirmarYEnviar,
        onCerrarClick = onCerrarClick,
        onVolverAMisTrabajos = onVolverAMisTrabajos,
        modifier = modifier,
        procesandoFoto = procesandoFoto,
        errorFoto = errorFoto,
        isSubmitting = isSubmitting,
        errorEnvio = errorEnvio,
        enviadoSinConexion = enviadoSinConexion
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarContent(
    trabajo: Trabajo?,
    veredicto: Veredicto?,
    observaciones: String,
    fotos: List<Foto>,
    mostrarResumen: Boolean,
    resultadoExitoso: Resultado?,
    sinConexion: Boolean,
    onSeleccionarVeredicto: (Veredicto) -> Unit,
    onActualizarObservaciones: (String) -> Unit,
    onAgregarFoto: () -> Unit,
    onEliminarFoto: (Int) -> Unit,
    onAbrirResumen: () -> Unit,
    onCerrarResumen: () -> Unit,
    onConfirmarYEnviar: () -> Unit,
    onCerrarClick: () -> Unit,
    onVolverAMisTrabajos: () -> Unit,
    modifier: Modifier = Modifier,
    procesandoFoto: Boolean = false,
    errorFoto: String? = null,
    isSubmitting: Boolean = false,
    errorEnvio: String? = null,
    /** Conectividad en el momento del envío (no la actual), para el texto de la pantalla de éxito. */
    enviadoSinConexion: Boolean = sinConexion
) {
    // Si ya se registró el resultado con éxito, mostramos la pantalla de confirmación/éxito
    if (resultadoExitoso != null) {
        ResultadoGuardadoScreen(
            resultado = resultadoExitoso,
            sinConexion = enviadoSinConexion,
            onVolverAMisTrabajos = onVolverAMisTrabajos,
            modifier = modifier
        )
        return
    }

    val esRechazadoSinObservacion = (veredicto == Veredicto.RECHAZADO) && observaciones.isBlank()
    val sePuedeConfirmar = puedeConfirmar(veredicto, observaciones) && !procesandoFoto

    // Con algo cargado, salir (atrás o la X) pide confirmación para no perderlo sin querer.
    val hayDatosCargados = veredicto != null || observaciones.isNotBlank() || fotos.isNotEmpty()
    var confirmarDescarte by rememberSaveable { mutableStateOf(false) }
    val salir: () -> Unit = {
        if (hayDatosCargados) confirmarDescarte = true else onCerrarClick()
    }
    BackHandler(enabled = hayDatosCargados) { confirmarDescarte = true }

    if (confirmarDescarte) {
        AlertDialog(
            onDismissRequest = { confirmarDescarte = false },
            title = { Text("¿Descartar el registro?", fontWeight = FontWeight.Bold) },
            text = { Text("Se van a perder el veredicto, las observaciones y las fotos que cargaste.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarDescarte = false
                        onCerrarClick()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Descartar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmarDescarte = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Seguir editando")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Registrar resultado",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (trabajo != null) {
                            Text(
                                text = "PIT ${trabajo.nroPit} · ${trabajo.direccion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = salir) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue
                )
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                PrimaryBottomButton(
                    texto = "Confirmar resultado",
                    enabled = sePuedeConfirmar,
                    onClick = onAbrirResumen
                )
            }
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Selector segmentado Aprobado / Rechazado
                Column {
                    Text(
                        text = "Veredicto de la inspección",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Botón Aprobado
                        val esAprobadoSeleccionado = veredicto == Veredicto.APROBADO
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (esAprobadoSeleccionado) StatusEnPlazoContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (esAprobadoSeleccionado) 2.dp else 1.dp,
                                    color = if (esAprobadoSeleccionado) StatusEnPlazoGreen else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSeleccionarVeredicto(Veredicto.APROBADO) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (esAprobadoSeleccionado) StatusEnPlazoGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Aprobado",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (esAprobadoSeleccionado) FontWeight.Bold else FontWeight.Normal,
                                    color = if (esAprobadoSeleccionado) StatusEnPlazoGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Botón Rechazado
                        val esRechazadoSeleccionado = veredicto == Veredicto.RECHAZADO
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (esRechazadoSeleccionado) StatusVencidoContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (esRechazadoSeleccionado) 2.dp else 1.dp,
                                    color = if (esRechazadoSeleccionado) StatusVencidoRed else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSeleccionarVeredicto(Veredicto.RECHAZADO) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = if (esRechazadoSeleccionado) StatusVencidoRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Rechazado",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (esRechazadoSeleccionado) FontWeight.Bold else FontWeight.Normal,
                                    color = if (esRechazadoSeleccionado) StatusVencidoRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Campo Observaciones multilínea
                Column {
                    OutlinedTextField(
                        value = observaciones,
                        onValueChange = onActualizarObservaciones,
                        label = { Text("Observaciones") },
                        placeholder = { Text("Escribí las observaciones detalladas…") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 120.dp),
                        minLines = 3,
                        maxLines = 5,
                        isError = esRechazadoSinObservacion,
                        supportingText = {
                            if (esRechazadoSinObservacion) {
                                Text(
                                    text = "Para rechazar, escribí una observación.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    )
                }

                // Sección Fotos
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fotos (${fotos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedButton(
                            onClick = onAgregarFoto,
                            enabled = !procesandoFoto,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            if (procesandoFoto) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (procesandoFoto) "Guardando…" else "Sacar foto")
                        }
                    }

                    if (errorFoto != null) {
                        Text(
                            text = errorFoto,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (fotos.isEmpty()) {
                        Text(
                            text = "No agregaste fotos aún. Tocá \"Sacar foto\" para adjuntar evidencia visual.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            fotos.forEachIndexed { index, foto ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = foto.rutaLocal?.let(::File) ?: foto.urlRemota,
                                                contentDescription = "Foto ${index + 1}",
                                                contentScale = ContentScale.Crop,
                                                placeholder = ColorPainter(MaterialTheme.colorScheme.outlineVariant),
                                                error = ColorPainter(MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Foto ${index + 1}",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }

                                        IconButton(onClick = { onEliminarFoto(index) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Eliminar foto",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo de Resumen
    if (mostrarResumen) {
        AlertDialog(
            onDismissRequest = onCerrarResumen,
            title = {
                Text(
                    text = "Resumen de inspección",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Revisá los datos antes de enviar:")

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Veredicto: ", fontWeight = FontWeight.Bold)
                        Text(
                            text = veredicto?.texto().orEmpty(),
                            color = veredicto?.color() ?: MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Observaciones: ${observaciones.ifBlank { "Sin observaciones" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = "Fotos adjuntas: ${fotos.size}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (errorEnvio != null) {
                        Text(
                            text = errorEnvio,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmarYEnviar,
                    enabled = !isSubmitting,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviando…")
                    } else {
                        Text(if (errorEnvio != null) "Reintentar" else "Enviar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onCerrarResumen,
                    enabled = !isSubmitting,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Volver a editar")
                }
            }
        )
    }
}

@Composable
fun ResultadoGuardadoScreen(
    resultado: Resultado,
    sinConexion: Boolean,
    onVolverAMisTrabajos: () -> Unit,
    modifier: Modifier = Modifier
) {
    // [sinConexion] es la conectividad al momento de enviar. Con conexión, Firestore lo manda en el
    // acto (las fotos, si hay, terminan de subirse en segundo plano); sin conexión queda en el celular.
    val titulo = if (sinConexion) "Resultado guardado en el celular" else "Resultado enviado"

    val mensaje = when {
        sinConexion -> "Se va a enviar solo cuando vuelva la señal. No tenés que hacer nada más."
        resultado.fotos.isNotEmpty() ->
            "La inspección se envió al servidor. Las fotos se terminan de subir en segundo plano."
        else -> "La inspección se envió al servidor."
    }

    val icono = if (sinConexion) Icons.Default.PhoneAndroid else Icons.Default.CheckCircle
    val sync = if (sinConexion) SyncEstado.PENDIENTE else SyncEstado.SINCRONIZADO

    // El resultado ya se guardó: "atrás" no vuelve al Detalle (que todavía lo muestra pendiente y
    // dejaría registrarlo otra vez), sino a la Lista, igual que "Volver a mis trabajos".
    BackHandler(onBack = onVolverAMisTrabajos)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                PrimaryBottomButton(
                    texto = "Volver a mis trabajos",
                    onClick = onVolverAMisTrabajos
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(if (sinConexion) StatusVenceProntoContainer else StatusEnPlazoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = if (sinConexion) StatusVenceProntoAmber else StatusEnPlazoGreen,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = titulo,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            SyncChip(sync = sync)
        }
    }
}

// PREVIEWS

@Preview(showBackground = true)
@Composable
fun RegistrarScreenEdicionPreview() {
    val trabajo = Trabajo(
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
        vencimiento = Instant.now(),
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp1",
        latitud = null,
        longitud = null
    )

    InspecTrackTheme {
        RegistrarContent(
            trabajo = trabajo,
            veredicto = Veredicto.APROBADO,
            observaciones = "Se verificó la instalación y se encuentra conforme a la normativa.",
            fotos = listOf(Foto(nombre = "foto1", rutaLocal = null, urlRemota = null)),
            mostrarResumen = false,
            resultadoExitoso = null,
            sinConexion = false,
            onSeleccionarVeredicto = {},
            onActualizarObservaciones = {},
            onAgregarFoto = {},
            onEliminarFoto = {},
            onAbrirResumen = {},
            onCerrarResumen = {},
            onConfirmarYEnviar = {},
            onCerrarClick = {},
            onVolverAMisTrabajos = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RegistrarScreenErrorValidacionPreview() {
    val trabajo = Trabajo(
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
        vencimiento = Instant.now(),
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp1",
        latitud = null,
        longitud = null
    )

    InspecTrackTheme {
        RegistrarContent(
            trabajo = trabajo,
            veredicto = Veredicto.RECHAZADO,
            observaciones = "", // Error de observación vacía
            fotos = emptyList(),
            mostrarResumen = false,
            resultadoExitoso = null,
            sinConexion = false,
            onSeleccionarVeredicto = {},
            onActualizarObservaciones = {},
            onAgregarFoto = {},
            onEliminarFoto = {},
            onAbrirResumen = {},
            onCerrarResumen = {},
            onConfirmarYEnviar = {},
            onCerrarClick = {},
            onVolverAMisTrabajos = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RegistrarScreenResumenPreview() {
    val trabajo = Trabajo(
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
        vencimiento = Instant.now(),
        estado = EstadoTrabajo.PENDIENTE,
        inspectorId = "insp1",
        latitud = null,
        longitud = null
    )

    InspecTrackTheme {
        RegistrarContent(
            trabajo = trabajo,
            veredicto = Veredicto.RECHAZADO,
            observaciones = "Falta tapa en caja de medidor y puesta a tierra sin certificar.",
            fotos = listOf(Foto(nombre = "foto1", rutaLocal = null, urlRemota = null)),
            mostrarResumen = true, // Muestra el diálogo de resumen
            resultadoExitoso = null,
            sinConexion = false,
            onSeleccionarVeredicto = {},
            onActualizarObservaciones = {},
            onAgregarFoto = {},
            onEliminarFoto = {},
            onAbrirResumen = {},
            onCerrarResumen = {},
            onConfirmarYEnviar = {},
            onCerrarClick = {},
            onVolverAMisTrabajos = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RegistrarScreenGuardadoSincronizadoPreview() {
    val resultado = Resultado(
        trabajoId = "1",
        inspectorId = "insp1",
        veredicto = Veredicto.APROBADO,
        observaciones = "Instalación conforme",
        fecha = Instant.now(),
        sync = SyncEstado.SINCRONIZADO,
        fotos = emptyList()
    )

    InspecTrackTheme {
        ResultadoGuardadoScreen(
            resultado = resultado,
            sinConexion = false,
            onVolverAMisTrabajos = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RegistrarScreenGuardadoPendientePreview() {
    val resultado = Resultado(
        trabajoId = "1",
        inspectorId = "insp1",
        veredicto = Veredicto.RECHAZADO,
        observaciones = "Rechazado por falta de precinto",
        fecha = Instant.now(),
        sync = SyncEstado.PENDIENTE,
        fotos = emptyList()
    )

    InspecTrackTheme {
        ResultadoGuardadoScreen(
            resultado = resultado,
            sinConexion = true,
            onVolverAMisTrabajos = {}
        )
    }
}
