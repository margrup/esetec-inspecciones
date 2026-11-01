package com.example.inspectrack.di

import com.example.inspectrack.data.repository.FakeAuthRepository
import com.example.inspectrack.data.repository.FakeConectividadRepository
import com.example.inspectrack.data.repository.FakeResultadoRepository
import com.example.inspectrack.data.repository.FakeTrabajoRepository
import com.example.inspectrack.data.repository.FirebaseAuthRepository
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

class AppContainer(
    useRealRepositories: Boolean = false
) {

    val trabajoRepository: TrabajoRepository by lazy {
        if (useRealRepositories) {
            FakeTrabajoRepository()
        } else {
            FakeTrabajoRepository()
        }
    }

    val resultadoRepository: ResultadoRepository by lazy {
        if (useRealRepositories) {
            FakeResultadoRepository(trabajoRepository)
        } else {
            FakeResultadoRepository(trabajoRepository)
        }
    }

    val authRepository: AuthRepository by lazy {
        if (useRealRepositories) {
            FirebaseAuthRepository(FirebaseAuth.getInstance(), FirebaseFirestore.getInstance())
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
}
