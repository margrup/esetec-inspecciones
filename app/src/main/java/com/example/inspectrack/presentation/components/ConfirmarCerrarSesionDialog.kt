package com.example.inspectrack.presentation.components

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.presentation.theme.InspecTrackTheme

/**
 * Confirmación al cerrar sesión. Si quedan [cantidad] inspecciones (o entregas de dibujo, si
 * [sonEntregasDeDibujo]) sin enviar al servidor, además avisa que no se van a enviar.
 */
@Composable
fun ConfirmarCerrarSesionDialog(
    cantidad: Int,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    sonEntregasDeDibujo: Boolean = false
) {
    val pendientes = when {
        sonEntregasDeDibujo && cantidad == 1 -> "1 entrega de dibujo"
        sonEntregasDeDibujo -> "$cantidad entregas de dibujo"
        cantidad == 1 -> "1 inspección"
        else -> "$cantidad inspecciones"
    }
    val texto = if (cantidad > 0) {
        "Tenés $pendientes sin enviar. Si cerrás sesión ahora no se van a enviar " +
            "hasta que vuelvas a entrar. ¿Cerrar sesión igual?"
    } else {
        "Para volver a usar la app vas a tener que ingresar de nuevo."
    }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("¿Cerrar sesión?", fontWeight = FontWeight.Bold) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cerrar sesión", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancelar,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun ConfirmarCerrarSesionDialogPreview() {
    InspecTrackTheme {
        ConfirmarCerrarSesionDialog(cantidad = 2, onConfirmar = {}, onCancelar = {})
    }
}

@Preview(showBackground = true, name = "Sin nada pendiente")
@Composable
fun ConfirmarCerrarSesionDialogSinPendientesPreview() {
    InspecTrackTheme {
        ConfirmarCerrarSesionDialog(cantidad = 0, onConfirmar = {}, onCancelar = {})
    }
}

@Preview(showBackground = true, name = "Dibujante con una entrega sin enviar")
@Composable
fun ConfirmarCerrarSesionDialogDibujantePreview() {
    InspecTrackTheme {
        ConfirmarCerrarSesionDialog(cantidad = 1, onConfirmar = {}, onCancelar = {}, sonEntregasDeDibujo = true)
    }
}
