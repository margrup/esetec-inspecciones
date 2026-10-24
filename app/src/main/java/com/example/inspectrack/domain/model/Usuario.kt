package com.example.inspectrack.domain.model

enum class Rol {
    INSPECTOR,
    SUPERVISOR
}

data class Usuario(
    val id: String,
    val nombre: String,
    val rol: Rol,
    val zona: String
)
