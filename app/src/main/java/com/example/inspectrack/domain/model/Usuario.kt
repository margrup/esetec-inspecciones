package com.example.inspectrack.domain.model

data class Usuario(
    val id: String,
    val nombre: String,
    val rol: Rol,
    val zona: Zona
)
