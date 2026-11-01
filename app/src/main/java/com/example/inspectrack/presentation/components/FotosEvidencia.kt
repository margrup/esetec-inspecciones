package com.example.inspectrack.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.example.inspectrack.domain.model.Foto

/**
 * Miniaturas de las fotos de un resultado, cargadas desde su URL de Storage con Coil.
 * Tocando una se ve grande. Las que todavía no se subieron se informan con un texto.
 */
@Composable
fun FotosEvidencia(
    fotos: List<Foto>,
    modifier: Modifier = Modifier
) {
    val subidas = fotos.mapNotNull { it.urlRemota }
    val sinSubir = fotos.size - subidas.size
    if (fotos.isEmpty()) return

    var ampliada by remember { mutableStateOf<String?>(null) }
    val fondo = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Fotos (${fotos.size})",
            style = MaterialTheme.typography.labelLarge
        )

        if (subidas.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subidas.forEachIndexed { i, url ->
                    AsyncImage(
                        model = url,
                        contentDescription = "Foto ${i + 1} de la inspección",
                        contentScale = ContentScale.Crop,
                        placeholder = fondo,
                        error = fondo,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { ampliada = url }
                    )
                }
            }
        }

        if (sinSubir > 0) {
            Text(
                text = if (sinSubir == 1) "1 foto todavía no se subió." else "$sinSubir fotos todavía no se subieron.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    ampliada?.let { url ->
        Dialog(onDismissRequest = { ampliada = null }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = url,
                        contentDescription = "Foto ampliada",
                        contentScale = ContentScale.Fit,
                        placeholder = fondo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
                TextButton(onClick = { ampliada = null }) {
                    Text("Cerrar", color = MaterialTheme.colorScheme.inverseOnSurface)
                }
            }
        }
    }
}
