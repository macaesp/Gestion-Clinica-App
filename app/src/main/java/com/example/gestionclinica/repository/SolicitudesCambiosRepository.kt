package com.example.gestionclinica.repository

import androidx.room.withTransaction
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.data.SolicitudCambioEntity
import com.example.gestionclinica.data.VersionDocumentoEntity
import com.example.gestionclinica.data.daos.SolicitudCambioDao
import com.example.gestionclinica.data.daos.VersionDocumentoDao
import com.example.gestionclinica.data.toDocumentoEntity
import com.example.gestionclinica.data.toSnapshot
import com.example.gestionclinica.data.toEntity
import com.example.gestionclinica.model.RegistroTrazabilidad
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SolicitudCambioRepository(private val database: AppDatabase) {
    private val solicitudes: SolicitudCambioDao = database.solicitudCambioDao()
    private val versiones: VersionDocumentoDao = database.versionDocumentoDao()

    fun observarSolicitudes() = solicitudes.observarTodas()

    suspend fun crear(
        documentoId: Int,
        solicitanteId: Int,
        motivo: String,
        camposAfectados: List<String>,
        propuesta: com.example.gestionclinica.model.Documento,
        solicitudAnteriorId: Int? = null
    ): Long = database.withTransaction {
        val vigente = database.documentoDao().buscarPorId(documentoId)
            ?: error("El documento ya no existe.")
        require(vigente.funcionarioId == propuesta.funcionarioId) {
            "La propuesta no corresponde al expediente del documento."
        }
        require(solicitudes.pendientesDelDocumento(documentoId) == 0) {
            "Ya existe una solicitud pendiente para este documento."
        }
        if (solicitudAnteriorId != null) {
            val anterior = solicitudes.buscarPorId(solicitudAnteriorId)
                ?: error("No se encontró la solicitud anterior.")
            require(
                anterior.estado == EstadoSolicitudCambio.RECHAZADA.name &&
                    anterior.documentoId == documentoId &&
                    anterior.solicitanteId == solicitanteId
            ) { "Solo puedes reenviar una solicitud rechazada propia." }
        }

        val ahora = fechaActual()
        val solicitud = SolicitudCambioEntity(
            documentoId = documentoId,
            solicitanteId = solicitanteId,
            fechaSolicitud = ahora,
            estado = EstadoSolicitudCambio.PENDIENTE.name,
            motivo = motivo.trim(),
            camposAfectados = camposAfectados.joinToString(", "),
            solicitudAnteriorId = solicitudAnteriorId,
            propuesta = propuesta.toEntity().toSnapshot()
        )
        val id = solicitudes.insertar(solicitud).toInt()
        database.trazabilidadDao().insertar(
            RegistroTrazabilidad(
                id = 0,
                documentoId = documentoId,
                usuarioId = solicitanteId,
                fechaHora = ahora,
                accionRealizada = "SOLICITUD DE CAMBIO",
                detalles = "Solicitud #$id enviada a revisión. Cambios: ${camposAfectados.joinToString(", ")}"
            )
        )
        id.toLong()
    }

    suspend fun aprobar(id: Int, revisorId: Int, observacion: String): Boolean =
        database.withTransaction {
            val solicitud = solicitudes.buscarPorId(id) ?: return@withTransaction false
            if (solicitud.estado != EstadoSolicitudCambio.PENDIENTE.name ||
                solicitud.solicitanteId == revisorId
            ) return@withTransaction false

            val documento = database.documentoDao().buscarPorId(solicitud.documentoId)
                ?: return@withTransaction false
            val ahora = fechaActual()
            val resuelta = solicitudes.resolverPendiente(
                id = id,
                estado = EstadoSolicitudCambio.APROBADA.name,
                observacion = observacion.trim(),
                revisorId = revisorId,
                fechaRevision = ahora
            )
            if (resuelta == 0) return@withTransaction false

            val numeroVersion = versiones.ultimaVersion(documento.id) + 1
            versiones.insertar(
                VersionDocumentoEntity(
                    documentoId = documento.id,
                    numeroVersion = numeroVersion,
                    fechaRegistro = ahora,
                    usuarioCambioId = revisorId,
                    solicitudId = solicitud.id,
                    contenido = documento.toSnapshot()
                )
            )
            database.documentoDao().actualizar(
                solicitud.propuesta.toDocumentoEntity(documento.id)
            )
            database.trazabilidadDao().insertar(
                RegistroTrazabilidad(
                    id = 0,
                    documentoId = documento.id,
                    usuarioId = revisorId,
                    fechaHora = ahora,
                    accionRealizada = "CAMBIO APROBADO",
                    detalles = "Solicitud #${solicitud.id} aprobada. Versión anterior: $numeroVersion. ${observacion.trim()}"
                        .trim()
                )
            )
            true
        }

    /** Edición inmediata y validación de RR. HH.; cierra solicitudes obsoletas atómicamente. */
    suspend fun actualizarDirectamentePorRecursosHumanos(
        documentoId: Int,
        usuarioId: Int,
        propuesta: com.example.gestionclinica.model.Documento,
        camposAfectados: List<String>
    ): Boolean = database.withTransaction {
        val actual = database.documentoDao().buscarPorId(documentoId)
            ?: return@withTransaction false
        require(propuesta.id == documentoId && propuesta.funcionarioId == actual.funcionarioId) {
            "La edición no corresponde al documento seleccionado."
        }
        require(propuesta.estado == "Vigente") {
            "Recursos Humanos debe confirmar que el documento está vigente."
        }

        val ahora = fechaActual()
        val pendientes = solicitudes.listarPendientesDelDocumento(documentoId)
        val numeroVersion = versiones.ultimaVersion(documentoId) + 1
        versiones.insertar(
            VersionDocumentoEntity(
                documentoId = documentoId,
                numeroVersion = numeroVersion,
                fechaRegistro = ahora,
                usuarioCambioId = usuarioId,
                solicitudId = null,
                contenido = actual.toSnapshot()
            )
        )

        val motivoCierre = "Cerrada por actualización directa de Recursos Humanos."
        pendientes.forEach { solicitud ->
            val cerrada = solicitudes.resolverPendiente(
                id = solicitud.id,
                estado = EstadoSolicitudCambio.CERRADA_DIRECTAMENTE.name,
                observacion = motivoCierre,
                revisorId = usuarioId,
                fechaRevision = ahora
            )
            if (cerrada > 0) {
                database.trazabilidadDao().insertar(
                    RegistroTrazabilidad(
                        id = 0,
                        documentoId = documentoId,
                        usuarioId = usuarioId,
                        fechaHora = ahora,
                        accionRealizada = "SOLICITUD CERRADA",
                        detalles = "Solicitud #${solicitud.id}: $motivoCierre"
                    )
                )
            }
        }

        database.documentoDao().actualizar(propuesta.toEntity())
        database.trazabilidadDao().insertar(
            RegistroTrazabilidad(
                id = 0,
                documentoId = documentoId,
                usuarioId = usuarioId,
                fechaHora = ahora,
                accionRealizada = "EDICIÓN DIRECTA RR. HH.",
                detalles = "Campos actualizados: ${camposAfectados.joinToString(", ")}. " +
                    "Documento marcado como vigente. Versión anterior: $numeroVersion."
            )
        )
        true
    }

    suspend fun rechazar(id: Int, revisorId: Int, motivo: String): Boolean =
        database.withTransaction {
            val solicitud = solicitudes.buscarPorId(id) ?: return@withTransaction false
            if (solicitud.estado != EstadoSolicitudCambio.PENDIENTE.name ||
                solicitud.solicitanteId == revisorId
            ) return@withTransaction false
            val ahora = fechaActual()
            val resuelta = solicitudes.resolverPendiente(
                id = id,
                estado = EstadoSolicitudCambio.RECHAZADA.name,
                observacion = motivo.trim(),
                revisorId = revisorId,
                fechaRevision = ahora
            )
            if (resuelta == 0) return@withTransaction false
            database.trazabilidadDao().insertar(
                RegistroTrazabilidad(
                    id = 0,
                    documentoId = solicitud.documentoId,
                    usuarioId = revisorId,
                    fechaHora = ahora,
                    accionRealizada = "CAMBIO RECHAZADO",
                    detalles = "Solicitud #${solicitud.id} rechazada: ${motivo.trim()}"
                )
            )
            true
        }

    private fun fechaActual(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
}

enum class EstadoSolicitudCambio {
    PENDIENTE,
    APROBADA,
    RECHAZADA,
    CERRADA_DIRECTAMENTE
}
