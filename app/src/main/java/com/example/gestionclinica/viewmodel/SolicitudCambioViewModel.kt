package com.example.gestionclinica.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.data.SolicitudCambioEntity
import com.example.gestionclinica.data.toDocumento
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.repository.EstadoSolicitudCambio
import com.example.gestionclinica.repository.SolicitudCambioRepository
import com.example.gestionclinica.security.SolicitudesCambios
import kotlinx.coroutines.launch

class SolicitudCambioViewModel(application: Application, database: AppDatabase) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, AppDatabase.getInstance(application))
    private val repository = SolicitudCambioRepository(database)
    val solicitudes = mutableStateListOf<SolicitudCambioEntity>()

    var mensaje by mutableStateOf<String?>(null)
        private set
    var procesando by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            repository.observarSolicitudes().collect { nuevas ->
                solicitudes.clear()
                solicitudes.addAll(nuevas)
            }
        }
    }

    fun enviar(usuario: Usuario, original: Documento, propuesta: Documento, motivo: String,
               camposAfectados: List<String>,
               funcionarios: List<Funcionario>, solicitudAnteriorId: Int? = null,
               alCompletar: (() -> Unit)? = null) {
        val funcionario = funcionarios.firstOrNull { it.id == original.funcionarioId }
        if (!SolicitudesCambios.puedeSolicitar(usuario, original, propuesta, funcionario)) {
            mensaje = "No tienes permiso para solicitar cambios en este documento."
            return
        }
        if (motivo.isBlank()) {
            mensaje = "Indica el motivo de la solicitud."
            return
        }
        viewModelScope.launch {
            procesando = true
            try {
                repository.crear(
                    original.id,
                    usuario.id,
                    motivo,
                    camposAfectados,
                    propuesta,
                    solicitudAnteriorId
                )
                mensaje = "Solicitud enviada a revisión. El documento vigente no se modificó."
                alCompletar?.invoke()
            } catch (e: Exception) {
                mensaje = e.message ?: "No se pudo enviar la solicitud."
            } finally {
                procesando = false
            }
        }
    }

    fun aprobar(usuario: Usuario, solicitud: SolicitudCambioEntity, comentario: String,
                documentos: List<Documento>, funcionarios: List<Funcionario>) {
        if (!puedeRevisar(usuario, solicitud, documentos, funcionarios)) {
            mensaje = "No tienes permiso para revisar esta solicitud."
            return
        }
        viewModelScope.launch {
            procesando = true
            try {
                val ok = repository.aprobar(solicitud.id, usuario.id, comentario)
                mensaje = if (ok) "Solicitud aprobada y documento actualizado."
                else "La solicitud ya fue resuelta o no pudo aplicarse."
            } catch (e: Exception) {
                mensaje = e.message ?: "No se pudo aprobar la solicitud."
            } finally {
                procesando = false
            }
        }
    }

    fun rechazar(usuario: Usuario, solicitud: SolicitudCambioEntity, motivo: String,
                 documentos: List<Documento>, funcionarios: List<Funcionario>) {
        if (motivo.isBlank()) {
            mensaje = "Escribe el motivo del rechazo."
            return
        }
        if (!puedeRevisar(usuario, solicitud, documentos, funcionarios)) {
            mensaje = "No tienes permiso para revisar esta solicitud."
            return
        }
        viewModelScope.launch {
            procesando = true
            try {
                val ok = repository.rechazar(solicitud.id, usuario.id, motivo)
                mensaje = if (ok) "Solicitud rechazada. Se conservó el documento vigente."
                else "La solicitud ya fue resuelta o no pudo actualizarse."
            } catch (e: Exception) {
                mensaje = e.message ?: "No se pudo rechazar la solicitud."
            } finally {
                procesando = false
            }
        }
    }

    fun puedeRevisar(usuario: Usuario?, solicitud: SolicitudCambioEntity,
                     documentos: List<Documento>, funcionarios: List<Funcionario>): Boolean =
        SolicitudesCambios.puedeRevisar(
            usuario,
            solicitud,
            documentos.firstOrNull { it.id == solicitud.documentoId },
            funcionarios.firstOrNull { it.id == solicitud.propuesta.funcionarioId }
        )

    fun puedeVerSolicitud(usuario: Usuario?, solicitud: SolicitudCambioEntity,
                          documentos: List<Documento>, funcionarios: List<Funcionario>): Boolean =
        SolicitudesCambios.puedeVerSolicitud(
            usuario,
            solicitud,
            documentos.firstOrNull { it.id == solicitud.documentoId },
            funcionarios.firstOrNull { it.id == solicitud.propuesta.funcionarioId }
        )

    fun propuestaComoDocumento(solicitud: SolicitudCambioEntity): Documento =
        solicitud.propuesta.toDocumento(solicitud.documentoId)

    fun limpiarMensaje() { mensaje = null }

    fun esRechazada(solicitud: SolicitudCambioEntity): Boolean =
        solicitud.estado == EstadoSolicitudCambio.RECHAZADA.name
}
