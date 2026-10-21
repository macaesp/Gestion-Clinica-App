package com.example.gestionclinica.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gestionclinica.model.Documento

@Dao
interface DocumentoDao {
    @Query("SELECT * FROM documentos WHERE funcionarioId = :idFuncionario")
    suspend fun obtenerPorFuncionario(idFuncionario: Int): List<Documento>

    @Insert
    suspend fun insertarDocumento(documento: Documento): Long
}