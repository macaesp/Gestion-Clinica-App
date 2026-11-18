package com.example.gestionclinica

import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.security.ValidacionCuenta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionCuentaTest {
    @Test
    fun requiereNombreYRut() {
        assertEquals(
            "Completa el nombre y el RUT.",
            ValidacionCuenta.validar(" ", "", "claveSegura", RolUsuario.FUNCIONARIO, null)
        )
    }

    @Test
    fun rechazaContrasenaCorta() {
        assertEquals(
            "La contraseña debe tener al menos 8 caracteres.",
            ValidacionCuenta.validar("Ana", "12345678-9", "corta", RolUsuario.FUNCIONARIO, null)
        )
    }

    @Test
    fun jefaturaYAdministrativoNecesitanCentro() {
        listOf(RolUsuario.JEFATURA, RolUsuario.ADMINISTRATIVO).forEach { rol ->
            assertEquals(
                "Asigna un centro de salud a este perfil.",
                ValidacionCuenta.validar("Ana", "12345678-9", "claveSegura", rol, " ")
            )
        }
    }

    @Test
    fun otrosRolesNoNecesitanCentro() {
        RolUsuario.entries
            .filterNot { it == RolUsuario.JEFATURA || it == RolUsuario.ADMINISTRATIVO }
            .forEach { rol ->
                assertNull(
                    ValidacionCuenta.validar(" Ana ", "12345678-9", "claveSegura", rol, null)
                )
            }
    }
}
