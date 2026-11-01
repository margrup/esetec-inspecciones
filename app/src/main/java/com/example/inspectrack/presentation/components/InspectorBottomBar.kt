package com.example.inspectrack.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.inspectrack.presentation.theme.InspecTrackTheme

enum class SeccionInspector { LISTA, MAPA }

/** Barra inferior compartida por Lista y Mapa del inspector. */
@Composable
fun InspectorBottomBar(
    seccionActual: SeccionInspector,
    onListaClick: () -> Unit,
    onMapaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            selected = seccionActual == SeccionInspector.LISTA,
            onClick = { if (seccionActual != SeccionInspector.LISTA) onListaClick() },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text("Lista") }
        )
        NavigationBarItem(
            selected = seccionActual == SeccionInspector.MAPA,
            onClick = { if (seccionActual != SeccionInspector.MAPA) onMapaClick() },
            icon = { Icon(Icons.Default.Map, contentDescription = null) },
            label = { Text("Mapa") }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun InspectorBottomBarListaPreview() {
    InspecTrackTheme {
        InspectorBottomBar(seccionActual = SeccionInspector.LISTA, onListaClick = {}, onMapaClick = {})
    }
}

@Preview(showBackground = true)
@Composable
fun InspectorBottomBarMapaPreview() {
    InspecTrackTheme {
        InspectorBottomBar(seccionActual = SeccionInspector.MAPA, onListaClick = {}, onMapaClick = {})
    }
}
