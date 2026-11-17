package com.example.gestionclinica.security

import com.example.gestionclinica.model.RolUsuario

object ValidacionCuenta {

    fun validar(
        nombre: String,
        rutNormalizado: String,
        claveInicial: String,
        rol: RolUsuario,
        centroAsignado: String?
    ): String? {
        if (nombre.isBlank()) return "El nombre es obligatorio."
        if (rutNormalizado.isBlank()) return "El RUT es obligatorio."
        if (claveInicial.length < 6) return "La contraseña debe tener al menos 6 caracteres."
        if ((rol == RolUsuario.JEFATURA || rol == RolUsuario.ADMINISTRATIVO) && centroAsignado.isNullOrBlank()) {
            return "Se debe asignar un centro de salud a este rol."
        }
        return null
    }
}
