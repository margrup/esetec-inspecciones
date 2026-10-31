package com.example.inspectrack.presentation

enum class ErrorTipo {
    GENERICO,
    PRIMER_INGRESO_SIN_CONEXION
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
    data class Error(val mensaje: String, val tipo: ErrorTipo = ErrorTipo.GENERICO) : UiState<Nothing>
}
