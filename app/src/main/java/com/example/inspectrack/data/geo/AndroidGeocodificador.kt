package com.example.inspectrack.data.geo

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.inspectrack.domain.geo.AreaAmba
import com.example.inspectrack.domain.geo.Coordenadas
import com.example.inspectrack.domain.geo.Geocodificador
import com.example.inspectrack.domain.geo.armarConsultaGeocodificacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Geocodificador del sistema (android.location.Geocoder). Necesita conexión a Internet.
 *
 * - Android 13+ (API 33): usa la versión con listener, que no bloquea.
 * - Anteriores: usa la versión sincrónica (deprecada) en Dispatchers.IO.
 *
 * La búsqueda se limita al rectángulo del AMBA y además se descarta cualquier resultado que caiga
 * afuera, porque el límite es solo una preferencia para el proveedor.
 */
class AndroidGeocodificador(context: Context) : Geocodificador {

    private val appContext = context.applicationContext

    override suspend fun geocodificar(direccion: String, partido: String?): Coordenadas? {
        if (direccion.isBlank() || !Geocoder.isPresent()) return null
        val consulta = armarConsultaGeocodificacion(direccion, partido)
        val geocoder = Geocoder(appContext, Locale("es", "AR"))

        return try {
            val resultados = withTimeoutOrNull(TIMEOUT_MS) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    buscarConListener(geocoder, consulta)
                } else {
                    buscarSincronico(geocoder, consulta)
                }
            }.orEmpty()

            resultados
                .map { Coordenadas(it.latitude, it.longitude) }
                .firstOrNull(AreaAmba::contiene)
                .also { if (it == null) Log.w(TAG, "Sin resultados en el AMBA para \"$consulta\"") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Error geocodificando \"$consulta\"", e)
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun buscarConListener(geocoder: Geocoder, consulta: String): List<Address> =
        suspendCancellableCoroutine { cont ->
            geocoder.getFromLocationName(
                consulta, MAX_RESULTADOS,
                AreaAmba.LATITUD_SUR, AreaAmba.LONGITUD_OESTE,
                AreaAmba.LATITUD_NORTE, AreaAmba.LONGITUD_ESTE,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (cont.isActive) cont.resume(addresses)
                    }

                    override fun onError(errorMessage: String?) {
                        Log.w(TAG, "Geocoder: $errorMessage")
                        if (cont.isActive) cont.resume(emptyList())
                    }
                }
            )
        }

    @Suppress("DEPRECATION")
    private suspend fun buscarSincronico(geocoder: Geocoder, consulta: String): List<Address> =
        withContext(Dispatchers.IO) {
            geocoder.getFromLocationName(
                consulta, MAX_RESULTADOS,
                AreaAmba.LATITUD_SUR, AreaAmba.LONGITUD_OESTE,
                AreaAmba.LATITUD_NORTE, AreaAmba.LONGITUD_ESTE
            ).orEmpty()
        }

    private companion object {
        const val TAG = "InspecTrackGeo"
        const val MAX_RESULTADOS = 5
        const val TIMEOUT_MS = 10_000L
    }
}
