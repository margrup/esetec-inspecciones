package com.example.inspectrack.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.presentation.ErrorTipo
import com.example.inspectrack.presentation.UiState
import com.example.inspectrack.presentation.theme.InspecTrackTheme

@Composable
fun StateMessage(
    icono: ImageVector,
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    botonTexto: String? = null,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (botonTexto != null && onClick != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onClick,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(text = botonTexto)
            }
        }
    }
}

/**
 * Estado de error de una pantalla de datos: si es el primer ingreso sin conexión pide conexión
 * (ícono de sin señal); si no, muestra el error con el ícono de error. Los dos con "Reintentar".
 */
@Composable
fun ErrorDeCargaMessage(
    error: UiState.Error,
    titulo: String,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (error.tipo) {
        ErrorTipo.PRIMER_INGRESO_SIN_CONEXION -> StateMessage(
            icono = Icons.Default.WifiOff,
            titulo = "Primer ingreso sin conexión",
            texto = error.mensaje,
            botonTexto = "Reintentar conexión",
            onClick = onReintentar,
            modifier = modifier
        )
        ErrorTipo.SIN_CONEXION -> StateMessage(
            icono = Icons.Default.WifiOff,
            titulo = "Sin conexión",
            texto = error.mensaje,
            botonTexto = "Reintentar",
            onClick = onReintentar,
            modifier = modifier
        )
        ErrorTipo.GENERICO -> StateMessage(
            icono = Icons.Default.ErrorOutline,
            titulo = titulo,
            texto = error.mensaje,
            botonTexto = "Reintentar",
            onClick = onReintentar,
            modifier = modifier
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StateMessageVacioPreview() {
    InspecTrackTheme {
        StateMessage(
            icono = Icons.Default.Inbox,
            titulo = "Sin inspecciones pendientes",
            texto = "No tenés trabajos de inspección asignados por el momento."
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StateMessageErrorPreview() {
    InspecTrackTheme {
        StateMessage(
            icono = Icons.Default.ErrorOutline,
            titulo = "Error al cargar datos",
            texto = "Ocurrió un problema de comunicación al intentar actualizar la lista.",
            botonTexto = "Reintentar",
            onClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StateMessagePrimerIngresoPreview() {
    InspecTrackTheme {
        StateMessage(
            icono = Icons.Default.WifiOff,
            titulo = "Primer ingreso sin conexión",
            texto = "Se requiere conexión a Internet para sincronizar tus asignaciones por primera vez.",
            botonTexto = "Reintentar conexión",
            onClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StateMessageArchivoInvalidoPreview() {
    InspecTrackTheme {
        StateMessage(
            icono = Icons.Default.Description,
            titulo = "Archivo SEGEN no válido",
            texto = "El documento seleccionado no cumple con el formato .docx esperado.",
            botonTexto = "Seleccionar otro archivo",
            onClick = {}
        )
    }
}
