package com.example.gestionclinica.security

import com.example.gestionclinica.data.SolicitudCambioEntity
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.repository.EstadoSolicitudCambio
import com.example.gestionclinica.data.toDocumento

// quien puede ver las solicitudes (recursos humanos,y otros mas que se iran agregando a medida que se vean los roles)
object SolicitudesCambios {
    fun puedeSolicitar(
        usuario: Usuario?,
        documento: Documento,
        propuesta: Documento,
        funcionario: Funcionario?
    ): Boolean {
        usuario ?: return false
        funcionario ?: return false
        if (documento.funcionarioId != funcionario.id) return false
        val esTitular = AccesoporRol.puedeVerExpediente(usuario, funcionario) &&
            usuario.rol == RolUsuario.FUNCIONARIO
        val sensible = AccesoporRol.documentoEsSensible(documento) ||
            AccesoporRol.documentoEsSensible(propuesta)
        if (esTitular || usuario.rol == RolUsuario.RECURSOS_HUMANOS) return true
        if (sensible) return false
        return usuario.rol in setOf(RolUsuario.JEFATURA, RolUsuario.ADMINISTRATIVO) &&
            AccesoporRol.puedeVerExpediente(usuario, funcionario)
    }

    fun puedeRevisar(
        usuario: Usuario?,
        solicitud: SolicitudCambioEntity,
        documento: Documento?,
        funcionario: Funcionario?
    ): Boolean {
        usuario ?: return false
        documento ?: return false
        funcionario ?: return false
        if (solicitud.estado != EstadoSolicitudCambio.PENDIENTE.name ||
            solicitud.solicitanteId == usuario.id ||
            solicitud.documentoId != documento.id
        ) return false

        val propuesta = solicitud.propuesta.toDocumento(documento.id)
        val sensible = AccesoporRol.documentoEsSensible(documento) ||
            AccesoporRol.documentoEsSensible(propuesta)
        return when (usuario.rol) {
            RolUsuario.RECURSOS_HUMANOS -> true
            RolUsuario.JEFATURA ->
                AccesoporRol.puedeVerExpediente(usuario, funcionario) &&
                    !sensible
            else -> false
        }
    }

    fun puedeVerSolicitud(
        usuario: Usuario?,
        solicitud: SolicitudCambioEntity,
        documento: Documento?,
        funcionario: Funcionario?
    ): Boolean {
        usuario ?: return false
        if (usuario.id == solicitud.solicitanteId) {
            return documento != null && funcionario != null &&
                AccesoporRol.puedeVerExpediente(usuario, funcionario)
        }
        if (usuario.rol == RolUsuario.RECURSOS_HUMANOS && documento != null && funcionario != null) {
            return AccesoporRol.puedeVerExpediente(usuario, funcionario)
        }
        return puedeRevisar(usuario, solicitud, documento, funcionario)
    }
}
