package com.example.inspectrack.data.fotos

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.inspectrack.InspecTrackApp
import java.util.concurrent.TimeUnit

/**
 * Sube las fotos pendientes de un resultado. WorkManager lo ejecuta solo cuando hay red, lo
 * reintenta con espera creciente si falla y lo conserva aunque se cierre la app o se reinicie el celular.
 */
class SubirFotosWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val trabajoId = inputData.getString(CLAVE_TRABAJO_ID) ?: return Result.failure()
        val nombres = inputData.getStringArray(CLAVE_NOMBRES)?.toList().orEmpty()

        // Usa el Firestore del AppContainer: ya tiene configurada la caché persistente.
        val subidor = (applicationContext as InspecTrackApp).container.subidorFotos
            ?: return Result.success() // Repositorios Fake: no hay nada que subir.

        return if (subidor.subirPendientes(trabajoId, nombres)) Result.success() else Result.retry()
    }

    companion object {
        private const val CLAVE_TRABAJO_ID = "trabajoId"
        private const val CLAVE_NOMBRES = "nombres"

        /** Encola la subida de las fotos [nombres] del resultado de [trabajoId]. */
        fun programar(context: Context, trabajoId: String, nombres: List<String>) {
            val pedido = OneTimeWorkRequestBuilder<SubirFotosWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                // Reintentos: 30 s, 1 min, 2 min, 4 min... (WorkManager lo limita a 5 h como máximo).
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setInputData(
                    workDataOf(
                        CLAVE_TRABAJO_ID to trabajoId,
                        CLAVE_NOMBRES to nombres.toTypedArray()
                    )
                )
                .build()

            // Un solo trabajo por resultado: si ya hay uno esperando, no se duplica.
            WorkManager.getInstance(context)
                .enqueueUniqueWork("subir-fotos-$trabajoId", ExistingWorkPolicy.KEEP, pedido)
        }
    }
}
