package com.example.inspectrack.domain.usecase

import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.segen.SegenReader

class ImportarSegenUseCase(
    private val segenReader: SegenReader
) {
    suspend operator fun invoke(archivo: ByteArray): SegenLeido {
        return segenReader.leer(archivo)
    }
}
