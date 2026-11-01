package com.example.inspectrack.di

import com.example.inspectrack.BuildConfig
import com.example.inspectrack.data.demo.CargadorDatosDemo
import com.example.inspectrack.data.repository.FakeAuthRepository
import com.example.inspectrack.data.repository.FakeConectividadRepository
import com.example.inspectrack.data.repository.FakeResultadoRepository
import com.example.inspectrack.data.repository.FakeTrabajoRepository
import com.example.inspectrack.data.repository.FirebaseAuthRepository
import com.example.inspectrack.data.repository.FirestoreResultadoRepository
import com.example.inspectrack.data.repository.FirestoreTrabajoRepository
import com.example.inspectrack.data.segen.FakeSegenReader
import com.example.inspectrack.domain.repository.AuthRepository
import com.example.inspectrack.domain.repository.ConectividadRepository
import com.example.inspectrack.domain.repository.ResultadoRepository
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.segen.SegenReader
import com.example.inspectrack.domain.usecase.AsignarTrabajoUseCase
import com.example.inspectrack.domain.usecase.ImportarSegenUseCase
import com.example.inspectrack.domain.usecase.ObtenerTrabajosPriorizadosUseCase
import com.example.inspectrack.domain.usecase.RegistrarResultadoUseCase
import com.example.inspectrack.domain.usecase.VerHistorialUseCase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class AppContainer(
    private val useRealRepositories: Boolean = false
) {

    /**
     * Única instancia de Firestore de la app. La configuración se aplica acá, antes de cualquier uso
     * (Firestore no permite cambiarla después de la primera lectura o escritura).
     *
     * Caché persistente en disco: sin conexión se lee lo ya sincronizado y las escrituras quedan
     * encoladas hasta que vuelva Internet.
     */
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(TAMANIO_CACHE_BYTES)
                        .build()
                )
                .build()
        }
    }

    val trabajoRepository: TrabajoRepository by lazy {
        if (useRealRepositories) {
            FirestoreTrabajoRepository(firestore, authRepository)
        } else {
            FakeTrabajoRepository()
        }
    }

    val resultadoRepository: ResultadoRepository by lazy {
        if (useRealRepositories) {
            FirestoreResultadoRepository(firestore, trabajoRepository)
        } else {
            FakeResultadoRepository(trabajoRepository)
        }
    }

    val authRepository: AuthRepository by lazy {
        if (useRealRepositories) {
            FirebaseAuthRepository(FirebaseAuth.getInstance(), firestore)
        } else {
            FakeAuthRepository()
        }
    }

    val conectividadRepository: ConectividadRepository by lazy {
        if (useRealRepositories) {
            FakeConectividadRepository()
        } else {
            FakeConectividadRepository()
        }
    }

    val segenReader: SegenReader by lazy {
        if (useRealRepositories) {
            FakeSegenReader()
        } else {
            FakeSegenReader()
        }
    }

    /** Botón "Cargar datos de demo" del Panel: existe solo en builds debug y con Firebase. */
    val cargadorDatosDemo: CargadorDatosDemo? by lazy {
        if (useRealRepositories && BuildConfig.DEBUG) CargadorDatosDemo(firestore) else null
    }

    // Casos de Uso
    val obtenerTrabajosPriorizadosUseCase: ObtenerTrabajosPriorizadosUseCase by lazy {
        ObtenerTrabajosPriorizadosUseCase(trabajoRepository)
    }

    val verHistorialUseCase: VerHistorialUseCase by lazy {
        VerHistorialUseCase(trabajoRepository, resultadoRepository)
    }

    val registrarResultadoUseCase: RegistrarResultadoUseCase by lazy {
        RegistrarResultadoUseCase(resultadoRepository, trabajoRepository)
    }

    val importarSegenUseCase: ImportarSegenUseCase by lazy {
        ImportarSegenUseCase(segenReader)
    }

    val asignarTrabajoUseCase: AsignarTrabajoUseCase by lazy {
        AsignarTrabajoUseCase(trabajoRepository)
    }

    private companion object {
        const val TAMANIO_CACHE_BYTES = 100L * 1024 * 1024 // 100 MB
    }
}
