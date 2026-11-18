package com.example.gestionclinica.repository

import com.example.gestionclinica.data.DocumentoEntity
import com.example.gestionclinica.data.daos.DocumentoDao
import kotlinx.coroutines.flow.Flow

/** Encapsula las operaciones de persistencia de documentos. */
class DocumentoRepository(private val dao: DocumentoDao) {
    fun observarTodos(): Flow<List<DocumentoEntity>> = dao.observarTodos()

    suspend fun maxId(): Int? = dao.maxId()

    suspend fun insertar(documento: DocumentoEntity): Long = dao.insertar(documento)

    suspend fun actualizar(documento: DocumentoEntity) = dao.actualizar(documento)
}
