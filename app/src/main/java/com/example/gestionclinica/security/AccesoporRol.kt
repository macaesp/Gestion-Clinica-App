package com.example.gestionclinica.security

import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.EspecificacionDocumento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario

/** Reglas centrales de consulta. Las pantallas y navegación deben usar estas reglas. */
object AccesoporRol {
    fun puedeVerExpediente(usuario: Usuario?, funcionario: Funcionario): Boolean {
        usuario ?: return false
        return when (usuario.rol) {
            RolUsuario.FUNCIONARIO -> normalizar(usuario.rut) == normalizar(funcionario.rut)
            RolUsuario.RECURSOS_HUMANOS -> true
            RolUsuario.ADMINISTRADOR_SISTEMA -> false
            RolUsuario.JEFATURA,
            RolUsuario.ADMINISTRATIVO ->
                !usuario.centroAsignado.isNullOrBlank() &&
                    normalizar(usuario.centroAsignado) == normalizar(funcionario.centroSalud)
            RolUsuario.TI_CIBERSEGURIDAD,
            RolUsuario.SUPERVISOR_INSTITUCIONAL -> false
        }
    }

    fun puedeVerDocumento(
        usuario: Usuario?,
        documento: Documento,
        funcionario: Funcionario?
    ): Boolean {
        if (funcionario == null || !puedeVerExpediente(usuario, funcionario)) return false
        if (!documentoEsSensible(documento)) return true

        return usuario?.rol == RolUsuario.RECURSOS_HUMANOS ||
            (usuario?.rol == RolUsuario.FUNCIONARIO &&
                normalizar(usuario.rut) == normalizar(funcionario.rut))
    }

    fun documentoEsSensible(documento: Documento): Boolean {
        val campos = when (val detalle = documento.clasificacion) {
            is EspecificacionDocumento.Laboral -> listOf(detalle.subtipo)
            is EspecificacionDocumento.Permiso -> listOf(
                detalle.tipoSolicitud,
                detalle.respaldo
            )
            is EspecificacionDocumento.Capacitacion -> listOf(
                detalle.nombreCurso,
                detalle.certificadoRespaldo
            )
            EspecificacionDocumento.General -> emptyList()
        }
        val texto = campos.joinToString(" ").lowercase()
            .replace('á', 'a')
            .replace('é', 'e')
            .replace('í', 'i')
            .replace('ó', 'o')
            .replace('ú', 'u')
        return listOf("licencia medica", "antecedente medico", "dato de salud")
            .any(texto::contains)
    }

    private fun normalizar(valor: String): String =
        valor.trim().replace(".", "").uppercase()
}
