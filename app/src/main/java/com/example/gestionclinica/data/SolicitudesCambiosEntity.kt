package com.example.gestionclinica.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.gestionclinica.model.Documento

data class DocumentoSnapshot(
    val funcionarioId: Int,
    val usuarioCargaId: Int,
    val fechaCarga: String,
    val estado: String,
    val tipo: String,
    val subtipoLaboral: String? = null,
    val tipoSolicitud: String? = null,
    val respaldo: String? = null,
    val fechaInicio: String? = null,
    val fechaFin: String? = null,
    val estadoAprobacion: String? = null,
    val nombreCurso: String? = null,
    val certificadoRespaldo: String? = null,
    val cantidadHoras: Int? = null,
    val estadoValidacion: String? = null,
    val paginasEscaneadas: List<String> = emptyList(),
    val pdfEscaneado: String? = null
)

@Entity(
    tableName = "solicitudes_cambio_documento",
    indices = [Index("documentoId"), Index("solicitanteId"), Index("estado")]
)
data class SolicitudCambioEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val documentoId: Int,
    val solicitanteId: Int,
    val fechaSolicitud: String,
    val estado: String,
    val motivo: String,
    val camposAfectados: String,
    val observacionRevision: String? = null,
    val revisorId: Int? = null,
    val fechaRevision: String? = null,
    val solicitudAnteriorId: Int? = null,
    @Embedded(prefix = "propuesta_") val propuesta: DocumentoSnapshot
)

@Entity(
    tableName = "versiones_documento",
    indices = [Index(value = ["documentoId", "numeroVersion"], unique = true)]
)
data class VersionDocumentoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val documentoId: Int,
    val numeroVersion: Int,
    val fechaRegistro: String,
    val usuarioCambioId: Int,
    val solicitudId: Int? = null,
    @Embedded(prefix = "contenido_") val contenido: DocumentoSnapshot
)

fun DocumentoEntity.toSnapshot(): DocumentoSnapshot = DocumentoSnapshot(
    funcionarioId = funcionarioId,
    usuarioCargaId = usuarioCargaId,
    fechaCarga = fechaCarga,
    estado = estado,
    tipo = tipo,
    subtipoLaboral = subtipoLaboral,
    tipoSolicitud = tipoSolicitud,
    respaldo = respaldo,
    fechaInicio = fechaInicio,
    fechaFin = fechaFin,
    estadoAprobacion = estadoAprobacion,
    nombreCurso = nombreCurso,
    certificadoRespaldo = certificadoRespaldo,
    cantidadHoras = cantidadHoras,
    estadoValidacion = estadoValidacion,
    paginasEscaneadas = paginasEscaneadas,
    pdfEscaneado = pdfEscaneado
)

fun DocumentoSnapshot.toDocumentoEntity(id: Int): DocumentoEntity = DocumentoEntity(
    id = id,
    funcionarioId = funcionarioId,
    usuarioCargaId = usuarioCargaId,
    fechaCarga = fechaCarga,
    estado = estado,
    tipo = tipo,
    subtipoLaboral = subtipoLaboral,
    tipoSolicitud = tipoSolicitud,
    respaldo = respaldo,
    fechaInicio = fechaInicio,
    fechaFin = fechaFin,
    estadoAprobacion = estadoAprobacion,
    nombreCurso = nombreCurso,
    certificadoRespaldo = certificadoRespaldo,
    cantidadHoras = cantidadHoras,
    estadoValidacion = estadoValidacion,
    paginasEscaneadas = paginasEscaneadas,
    pdfEscaneado = pdfEscaneado
)

fun DocumentoSnapshot.toDocumento(id: Int): Documento = toDocumentoEntity(id).toModel()
