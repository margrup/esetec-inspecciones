package com.example.inspectrack.domain.repository

import com.example.inspectrack.domain.model.Trabajo

interface TrabajoRepository {
    suspend fun getTrabajos(): List<Trabajo>
    suspend fun getTrabajoById(id: String): Trabajo?
}
