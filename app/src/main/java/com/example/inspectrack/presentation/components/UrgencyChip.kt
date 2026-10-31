package com.example.inspectrack.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.Urgencia
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.StatusEnPlazoContainer
import com.example.inspectrack.presentation.theme.StatusEnPlazoGreen
import com.example.inspectrack.presentation.theme.StatusVenceProntoAmber
import com.example.inspectrack.presentation.theme.StatusVenceProntoContainer
import com.example.inspectrack.presentation.theme.StatusVencidoContainer
import com.example.inspectrack.presentation.theme.StatusVencidoRed
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun UrgencyChip(
    urgencia: Urgencia,
    vencimiento: Instant,
    modifier: Modifier = Modifier,
    ahora: Instant = Instant.now()
) {
    val (backgroundColor, contentColor, icon) = when (urgencia) {
        Urgencia.VENCIDO -> Triple(
            StatusVencidoContainer,
            StatusVencidoRed,
            Icons.Default.Error
        )
        Urgencia.VENCE_PRONTO -> Triple(
            StatusVenceProntoContainer,
            StatusVenceProntoAmber,
            Icons.Default.Schedule
        )
        Urgencia.EN_PLAZO -> Triple(
            StatusEnPlazoContainer,
            StatusEnPlazoGreen,
            Icons.Default.CheckCircle
        )
    }

    val texto = obtenerTextoUrgencia(urgencia, vencimiento, ahora)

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

private fun obtenerTextoUrgencia(
    urgencia: Urgencia,
    vencimiento: Instant,
    ahora: Instant
): String {
    val zoneId = ZoneId.systemDefault()
    val fechaVencimiento = vencimiento.atZone(zoneId)
    val fechaAhora = ahora.atZone(zoneId)
    val formatterDiaMes = DateTimeFormatter.ofPattern("dd/MM")

    return when (urgencia) {
        Urgencia.VENCIDO -> "VENCIDO · ${fechaVencimiento.format(formatterDiaMes)}"
        Urgencia.VENCE_PRONTO -> {
            val esMismoDia = fechaVencimiento.toLocalDate() == fechaAhora.toLocalDate()
            val esManana = fechaVencimiento.toLocalDate() == fechaAhora.toLocalDate().plusDays(1)
            when {
                esMismoDia -> {
                    val formatterHora = DateTimeFormatter.ofPattern("HH:mm")
                    "Vence hoy ${fechaVencimiento.format(formatterHora)}"
                }
                esManana -> "Vence mañana"
                else -> "Vence ${fechaVencimiento.format(formatterDiaMes)}"
            }
        }
        Urgencia.EN_PLAZO -> "Vence ${fechaVencimiento.format(formatterDiaMes)}"
    }
}

@Preview(showBackground = true)
@Composable
fun UrgencyChipVencidoPreview() {
    InspecTrackTheme {
        UrgencyChip(
            urgencia = Urgencia.VENCIDO,
            vencimiento = Instant.now().minusSeconds(86400)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun UrgencyChipVenceProntoHoyPreview() {
    InspecTrackTheme {
        UrgencyChip(
            urgencia = Urgencia.VENCE_PRONTO,
            vencimiento = Instant.now().plusSeconds(18000)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun UrgencyChipVenceProntoMananaPreview() {
    InspecTrackTheme {
        UrgencyChip(
            urgencia = Urgencia.VENCE_PRONTO,
            vencimiento = Instant.now().plusSeconds(86400)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun UrgencyChipEnPlazoPreview() {
    InspecTrackTheme {
        UrgencyChip(
            urgencia = Urgencia.EN_PLAZO,
            vencimiento = Instant.now().plusSeconds(86400 * 6)
        )
    }
}
