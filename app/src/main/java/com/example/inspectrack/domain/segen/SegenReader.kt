package com.example.inspectrack.domain.segen

import com.example.inspectrack.domain.model.Trabajo
import java.io.InputStream

interface SegenReader {
    suspend fun leerTrabajos(inputStream: InputStream): List<Trabajo>
}
