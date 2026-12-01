package com.example.inspectrack.presentation.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.example.inspectrack.domain.geo.armarConsultaGeocodificacion

// "Cómo llegar" y "Llamar" de los detalles del inspector y del supervisor.

/** Abre la app de mapas en la dirección. Devuelve false si no hay ninguna app que pueda abrirla. */
fun abrirMapa(context: Context, latitud: Double?, longitud: Double?, direccion: String, partido: String?): Boolean {
    val uri = if (latitud != null && longitud != null) {
        "geo:$latitud,$longitud?q=$latitud,$longitud(${Uri.encode(direccion)})".toUri()
    } else {
        // Sin coordenadas: Maps busca la dirección en texto, con partido y provincia para que no sea ambigua.
        "geo:0,0?q=${Uri.encode(armarConsultaGeocodificacion(direccion, partido))}".toUri()
    }
    return abrirIntent(context, Intent(Intent.ACTION_VIEW, uri))
}

/** Abre el marcador con el número. Devuelve false si el dispositivo no tiene app de teléfono. */
fun llamarTelefono(context: Context, telefono: String): Boolean =
    abrirIntent(context, Intent(Intent.ACTION_DIAL, "tel:$telefono".toUri()))

/** startActivity sin cerrar la app si no hay quien abra el intent (tablet, emulador sin Maps, etc.). */
private fun abrirIntent(context: Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
