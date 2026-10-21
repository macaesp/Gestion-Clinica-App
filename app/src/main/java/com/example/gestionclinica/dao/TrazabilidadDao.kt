package com.example.gestionclinica.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gestionclinica.model.RegistroTrazabilidad

@Dao
interface TrazabilidadDao {
    @Query("SELECT * FROM trazabilidad ORDER BY id DESC")
    suspend fun obtenerHistorial(): List<RegistroTrazabilidad>

    @Insert
    suspend fun insertarRegistro(registro: RegistroTrazabilidad)
}