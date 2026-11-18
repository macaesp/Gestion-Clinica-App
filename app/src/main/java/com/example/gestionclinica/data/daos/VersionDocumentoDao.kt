package com.example.gestionclinica.data.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gestionclinica.data.VersionDocumentoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VersionDocumentoDao {
    @Query("SELECT * FROM versiones_documento WHERE documentoId = :documentoId ORDER BY numeroVersion DESC")
    fun observarPorDocumento(documentoId: Int): Flow<List<VersionDocumentoEntity>>

    @Query("SELECT * FROM versiones_documento WHERE documentoId = :documentoId ORDER BY numeroVersion DESC")
    suspend fun listarPorDocumento(documentoId: Int): List<VersionDocumentoEntity>

    @Query("SELECT COALESCE(MAX(numeroVersion), 0) FROM versiones_documento WHERE documentoId = :documentoId")
    suspend fun ultimaVersion(documentoId: Int): Int

    @Insert
    suspend fun insertar(version: VersionDocumentoEntity): Long
}
