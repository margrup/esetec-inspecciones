package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.Trabajo
import com.example.inspectrack.domain.repository.TrabajoRepository
import com.example.inspectrack.domain.segen.SegenReader
import java.io.InputStream

class ImportarSegenUseCase(
    private val segenReader: SegenReader,
    private val trabajoRepository: TrabajoRepository
) {
    suspend operator fun invoke(inputStream: InputStream): List<Trabajo> {
        val trabajos = segenReader.leerTrabajos(inputStream)
        trabajos.forEach { trabajo ->
            trabajoRepository.guardar(trabajo)
        }
        return trabajos
    }
}
