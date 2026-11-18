package com.example.gestionclinica.data.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gestionclinica.data.SolicitudCambioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SolicitudCambioDao {
    @Query("SELECT * FROM solicitudes_cambio_documento ORDER BY id DESC")
    fun observarTodas(): Flow<List<SolicitudCambioEntity>>

    @Query("SELECT * FROM solicitudes_cambio_documento WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): SolicitudCambioEntity?

    @Query("SELECT COUNT(*) FROM solicitudes_cambio_documento WHERE documentoId = :documentoId AND estado = 'PENDIENTE'")
    suspend fun pendientesDelDocumento(documentoId: Int): Int

    @Query("SELECT * FROM solicitudes_cambio_documento WHERE documentoId = :documentoId AND estado = 'PENDIENTE'")
    suspend fun listarPendientesDelDocumento(documentoId: Int): List<SolicitudCambioEntity>

    @Insert
    suspend fun insertar(solicitud: SolicitudCambioEntity): Long

    @Query("UPDATE solicitudes_cambio_documento SET estado = :estado, observacionRevision = :observacion, revisorId = :revisorId, fechaRevision = :fechaRevision WHERE id = :id AND estado = 'PENDIENTE'")
    suspend fun resolverPendiente(
        id: Int,
        estado: String,
        observacion: String,
        revisorId: Int,
        fechaRevision: String
    ): Int
}
