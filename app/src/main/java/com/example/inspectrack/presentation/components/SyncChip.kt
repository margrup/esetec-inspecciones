package com.example.inspectrack.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.SyncEstado
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.StatusEnPlazoContainer
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVenceProntoAmber
import com.example.inspectrack.presentation.theme.StatusVenceProntoContainer

@Composable
fun SyncChip(
    sync: SyncEstado,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, contentColor, icon, texto) = when (sync) {
        SyncEstado.SINCRONIZADO -> SyncChipData(
            StatusEnPlazoContainer,
            StatusEnPlazoGreen,
            Icons.Default.CloudDone,
            "Sincronizado"
        )
        SyncEstado.PENDIENTE -> SyncChipData(
            StatusVenceProntoContainer,
            StatusVenceProntoAmber,
            Icons.Default.CloudUpload,
            "Pendiente de sincronizar"
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor
        )
    }
}

private data class SyncChipData(
    val backgroundColor: Color,
    val contentColor: Color,
    val icon: ImageVector,
    val texto: String
)

@Preview(showBackground = true)
@Composable
fun SyncChipSincronizadoPreview() {
    InspecTrackTheme {
        SyncChip(sync = SyncEstado.SINCRONIZADO)
    }
}

@Preview(showBackground = true)
@Composable
fun SyncChipPendientePreview() {
    InspecTrackTheme {
        SyncChip(sync = SyncEstado.PENDIENTE)
    }
}
