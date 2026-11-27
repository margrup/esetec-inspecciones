package com.example.inspectrack.presentation

enum class ErrorTipo {
    GENERICO,
    PRIMER_INGRESO_SIN_CONEXION,
    /** Falta un dato que no está guardado en el celular y hace falta conexión para traerlo. */
    SIN_CONEXION
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
    data class Error(val mensaje: String, val tipo: ErrorTipo = ErrorTipo.GENERICO) : UiState<Nothing>
}

/**
 * Error al cargar datos. Los repositorios terminan sus Flows con una excepción cuyo mensaje ya es
 * para el usuario; si no trae mensaje, se usa [porDefecto].
 */
fun errorDeCarga(e: Throwable, porDefecto: String): UiState.Error =
    UiState.Error(e.message?.takeIf { it.isNotBlank() } ?: porDefecto)
