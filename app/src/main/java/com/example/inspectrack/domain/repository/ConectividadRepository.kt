package com.example.inspectrack.domain.repository

import kotlinx.coroutines.flow.Flow

interface ConectividadRepository {
    val enLinea: Flow<Boolean>
}
