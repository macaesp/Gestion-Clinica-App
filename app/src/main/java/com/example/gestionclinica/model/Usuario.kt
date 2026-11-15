package com.example.gestionclinica.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RolUsuario {
    FUNCIONARIO,
    ADMINISTRATIVO,
    JEFATURA,
    RECURSOS_HUMANOS,
    ADMINISTRADOR_SISTEMA,
    TI_CIBERSEGURIDAD,
    SUPERVISOR_INSTITUCIONAL
}

@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val rut: String,
    val rol: RolUsuario,
    val activo: Boolean,
    val centroAsignado: String? = null
)
