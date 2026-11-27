package com.example.inspectrack.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.Veredicto
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.StatusEnPlazoContainer
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVencidoContainer
import com.example.inspectrack.presentation.theme.StatusVencidoRed

/** Color principal del veredicto: verde si se aprobó, rojo si se rechazó. */
fun Veredicto.color(): Color = when (this) {
    Veredicto.APROBADO -> StatusEnPlazoGreen
    Veredicto.RECHAZADO -> StatusVencidoRed
}

/** Texto para mostrar del veredicto (no el nombre interno del enum). */
fun Veredicto.texto(): String = when (this) {
    Veredicto.APROBADO -> "Aprobado"
    Veredicto.RECHAZADO -> "Rechazado"
}

/** Chip "Aprobado" (verde) o "Rechazado" (rojo), con ícono. Lo usan la Lista y el Detalle. */
@Composable
fun VeredictoChip(
    veredicto: Veredicto,
    modifier: Modifier = Modifier
) {
    val (fondo, icono, texto) = when (veredicto) {
        Veredicto.APROBADO -> Triple(StatusEnPlazoContainer, Icons.Default.CheckCircle, veredicto.texto())
        Veredicto.RECHAZADO -> Triple(StatusVencidoContainer, Icons.Default.Cancel, veredicto.texto())
    }
    val color = veredicto.color()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fondo)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(showBackground = true)
@Composable
fun VeredictoChipAprobadoPreview() {
    InspecTrackTheme { VeredictoChip(veredicto = Veredicto.APROBADO) }
}

@Preview(showBackground = true)
@Composable
fun VeredictoChipRechazadoPreview() {
    InspecTrackTheme { VeredictoChip(veredicto = Veredicto.RECHAZADO) }
}
