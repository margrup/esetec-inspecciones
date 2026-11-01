package com.example.inspectrack.presentation.arranque

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.presentation.theme.InspecTrackTheme
import com.example.inspectrack.presentation.theme.PrimaryBlue

/** Primera pantalla al abrir la app: decide si va al Login o directo a la Lista / el Panel. */
@Composable
fun ArranqueScreen(
    viewModel: ArranqueViewModel,
    onSesionRecuperada: (Usuario) -> Unit,
    onIrAlLogin: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()

    LaunchedEffect(estado) {
        when (val e = estado) {
            is EstadoArranque.SesionRecuperada -> onSesionRecuperada(e.usuario)
            EstadoArranque.IrAlLogin -> onIrAlLogin()
            EstadoArranque.Verificando -> Unit
        }
    }

    PantallaDeCarga()
}

@Composable
fun PantallaDeCarga(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PrimaryBlue),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "InspecTrack",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
        )
        Spacer(modifier = Modifier.height(24.dp))
        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaDeCargaPreview() {
    InspecTrackTheme { PantallaDeCarga() }
}
