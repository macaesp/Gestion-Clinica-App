package com.example.gestionclinica.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trazabilidad")
data class RegistroTrazabilidad(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val documentoId: Int,
    val usuarioId: Int,
    val fechaHora: String,
    val accionRealizada: String,
    val detalles: String?
)