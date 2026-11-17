package com.example.gestionclinica.security

import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario

object AccesoporRol {

    fun puedeVerExpediente(usuario: Usuario?, funcionario: Funcionario): Boolean {
        if (usuario == null) return false
        return when (usuario.rol) {
            RolUsuario.FUNCIONARIO -> usuario.rut == funcionario.rut
            RolUsuario.JEFATURA, RolUsuario.ADMINISTRATIVO -> {
                val centro = usuario.centroAsignado
                centro.isNullOrBlank() || centro.equals(funcionario.centroSalud, ignoreCase = true)
            }
            RolUsuario.RECURSOS_HUMANOS,
            RolUsuario.ADMINISTRADOR_SISTEMA,
            RolUsuario.TI_CIBERSEGURIDAD,
            RolUsuario.SUPERVISOR_INSTITUCIONAL -> true
        }
    }

    fun puedeVerDocumento(
        usuario: Usuario?,
        documento: Documento,
        funcionario: Funcionario?
    ): Boolean {
        if (usuario == null) return false
        return when (usuario.rol) {
            RolUsuario.FUNCIONARIO -> {
                if (funcionario != null) usuario.rut == funcionario.rut
                else documento.usuarioCargaId == usuario.id
            }
            RolUsuario.JEFATURA, RolUsuario.ADMINISTRATIVO -> {
                val centro = usuario.centroAsignado
                if (centro.isNullOrBlank() || funcionario == null) true
                else centro.equals(funcionario.centroSalud, ignoreCase = true)
            }
            RolUsuario.RECURSOS_HUMANOS,
            RolUsuario.ADMINISTRADOR_SISTEMA,
            RolUsuario.TI_CIBERSEGURIDAD,
            RolUsuario.SUPERVISOR_INSTITUCIONAL -> true
        }
    }
}
