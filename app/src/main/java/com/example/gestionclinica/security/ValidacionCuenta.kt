package com.example.gestionclinica.security

import com.example.gestionclinica.model.RolUsuario


// validar cuentas
object ValidacionCuenta {
    fun validar(
        nombre: String,
        rutNormalizado: String,
        claveInicial: String,
        rol: RolUsuario,
        centroAsignado: String?
    ): String? {
        if (nombre.trim().isBlank() || rutNormalizado.isBlank()) {
            return "Completa el nombre y el RUT."
        }
        if (claveInicial.length < 8) {
            return "La contraseña debe tener al menos 8 caracteres."
        }
        if (rol in setOf(RolUsuario.JEFATURA, RolUsuario.ADMINISTRATIVO) &&
            centroAsignado.isNullOrBlank()
        ) {
            return "Asigna un centro de salud a este perfil."
        }
        return null
    }
}
