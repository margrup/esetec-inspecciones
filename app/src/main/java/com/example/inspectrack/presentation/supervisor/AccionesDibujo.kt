package com.example.inspectrack.presentation.supervisor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.Resultado
import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.presentation.theme.PrimaryBlue
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVenceProntoAmber
import com.example.inspectrack.presentation.theme.StatusVencidoRed
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Piezas de la derivación a dibujo que comparten la tarjeta del Panel y el Detalle del supervisor.

/** "Pendiente", "Completado · Aprobado", "En dibujo · Carlos Ruiz" o "Dibujo entregado". */
@Composable
internal fun EstadoTrabajoBadge(trabajo: Trabajo, resultado: Resultado?) {
    val (texto, color) = when (trabajo.estado) {
        EstadoTrabajo.PENDIENTE -> "Pendiente" to StatusVenceProntoAmber
        EstadoTrabajo.COMPLETADO -> {
            val veredicto = when (resultado?.veredicto) {
                Veredicto.APROBADO -> " · Aprobado"
                Veredicto.RECHAZADO -> " · Rechazado"
                null -> ""
            }
            val color = if (resultado?.veredicto == Veredicto.RECHAZADO) StatusVencidoRed else StatusEnPlazoGreen
            "Completado$veredicto" to color
        }
        EstadoTrabajo.EN_DIBUJO ->
            ("En dibujo" + (trabajo.dibujanteNombre?.let { " · $it" } ?: "")) to PrimaryBlue
        EstadoTrabajo.DIBUJO_ENTREGADO -> "Dibujo entregado" to StatusEnPlazoGreen
    }
    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color
    )
}

/**
 * Botón con la lista de dibujantes. Elegir uno no deriva directo: primero pide confirmación
 * ("¿Derivar el trabajo de … a …?") y recién con "Derivar" llama a [onConfirmado].
 */
@Composable
internal fun SelectorDibujante(
    texto: String,
    trabajo: Trabajo,
    dibujantes: List<Usuario>,
    onConfirmado: (Usuario) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAbierto by remember { mutableStateOf(false) }
    var elegido by remember { mutableStateOf<Usuario?>(null) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { menuAbierto = true },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(imageVector = Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(texto)
        }
        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
            if (dibujantes.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No hay dibujantes disponibles en tu zona") },
                    onClick = { menuAbierto = false },
                    enabled = false
                )
            }
            dibujantes.forEach { dibujante ->
                DropdownMenuItem(
                    text = { Text(dibujante.nombre) },
                    onClick = {
                        menuAbierto = false
                        elegido = dibujante
                    }
                )
            }
        }
    }

    elegido?.let { dibujante ->
        ConfirmarDerivacionDialog(
            trabajo = trabajo,
            dibujante = dibujante,
            onDerivar = {
                elegido = null
                onConfirmado(dibujante)
            },
            onCancelar = { elegido = null }
        )
    }
}

/** "¿Derivar el trabajo de {dirección} (PIT {pit}) a {dibujante}?" con "Cancelar" y "Derivar". */
@Composable
fun ConfirmarDerivacionDialog(
    trabajo: Trabajo,
    dibujante: Usuario,
    onDerivar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Derivar a dibujo", fontWeight = FontWeight.Bold) },
        text = { Text("¿Derivar el trabajo de ${trabajo.direccion} (PIT ${trabajo.nroPit}) a ${dibujante.nombre}?") },
        confirmButton = {
            TextButton(onClick = onDerivar, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Derivar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancelar")
            }
        }
    )
}

/** Deshace la derivación (vuelve a COMPLETADO), con confirmación. */
@Composable
internal fun BotonCancelarDerivacion(
    trabajo: Trabajo,
    onConfirmado: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmando by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { confirmando = true },
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Text("Cancelar derivación", color = MaterialTheme.colorScheme.error)
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("Cancelar derivación", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Cancelar la derivación de ${trabajo.direccion} (PIT ${trabajo.nroPit})? " +
                        "El trabajo vuelve a Completado" +
                        (trabajo.dibujanteNombre?.let { " y $it deja de verlo." } ?: ".")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmando = false
                        onConfirmado()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancelar derivación", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmando = false }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text("Volver")
                }
            }
        )
    }
}

/** Link al CAD (se abre en el navegador), observación y fecha de entrega. */
@Composable
internal fun EntregaDibujo(trabajo: Trabajo) {
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        trabajo.cadUrl?.let { url ->
            Text(
                text = url,
                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                color = PrimaryBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { runCatching { uriHandler.openUri(url) } }
                    .padding(vertical = 4.dp)
            )
        }
        trabajo.observacionDibujo?.let { observacion ->
            Text(
                text = "Observación: $observacion",
                style = MaterialTheme.typography.bodySmall
            )
        }
        trabajo.fechaEntregaDibujo?.let { fecha ->
            Text(
                text = "Entregado el ${formatearFechaPanel(fecha)}" +
                    (trabajo.dibujanteNombre?.let { " por $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun formatearFechaPanel(fecha: Instant): String =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault()).format(fecha)
