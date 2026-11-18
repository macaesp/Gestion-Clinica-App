package com.example.gestionclinica

import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.ui.components.puedeGestionarFuncionarios
import com.example.gestionclinica.ui.components.puedeRegistrarDocumentos
import com.example.gestionclinica.ui.components.puedeVerAuditoria
import com.example.gestionclinica.ui.components.puedeGestionarCuentas
import org.junit.Assert.assertEquals
import org.junit.Test

class PermisosRolTest {
    @Test
    fun permisosDeRegistroPorRol() {
        assertEquals(
            setOf(
                RolUsuario.FUNCIONARIO,
                RolUsuario.JEFATURA,
                RolUsuario.RECURSOS_HUMANOS
            ),
            RolUsuario.entries.filter { it.puedeRegistrarDocumentos() }.toSet()
        )
    }

    @Test
    fun permisosDeAuditoriaYGestionDeFuncionarios() {
        assertEquals(
            setOf(RolUsuario.ADMINISTRADOR_SISTEMA, RolUsuario.TI_CIBERSEGURIDAD),
            RolUsuario.entries.filter { it.puedeVerAuditoria() }.toSet()
        )
        assertEquals(
            setOf(RolUsuario.RECURSOS_HUMANOS),
            RolUsuario.entries.filter { it.puedeGestionarFuncionarios() }.toSet()
        )
        assertEquals(
            setOf(RolUsuario.RECURSOS_HUMANOS, RolUsuario.ADMINISTRADOR_SISTEMA),
            RolUsuario.entries.filter { it.puedeGestionarCuentas() }.toSet()
        )
    }
}
