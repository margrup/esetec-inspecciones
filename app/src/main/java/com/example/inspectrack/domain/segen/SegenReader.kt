package com.example.inspectrack.domain.segen

import com.example.inspectrack.domain.model.SegenLeido

interface SegenReader {
    suspend fun leer(archivo: ByteArray): SegenLeido
}
