package com.example.gestionclinica

import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.EspecificacionDocumento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.security.AccesoporRol
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccesoporRolTest {
    private val cesfam = Funcionario(
        id = 10,
        rut = "12.345.678-9",
        nombre = "Funcionario Uno",
        centroSalud = "CESFAM",
        cargo = "Enfermería",
        profesion = "Enfermera",
        tipoContrato = "Planta",
        fechaIngreso = "2020-01-01",
        situacionContractual = "Vigente",
        estado = "Activo"
    )

    private val cecosf = cesfam.copy(id = 11, rut = "15.678.901-2", centroSalud = "CECOSF")

    @Test
    fun funcionarioSoloPuedeVerSuPropioExpediente() {
        val cuenta = usuario("12.345.678-9", RolUsuario.FUNCIONARIO)

        assertTrue(AccesoporRol.puedeVerExpediente(cuenta, cesfam))
        assertFalse(AccesoporRol.puedeVerExpediente(cuenta, cecosf))
    }

    @Test
    fun jefaturaYAdministrativoQuedanLimitadosAlCentroAsignado() {
        listOf(RolUsuario.JEFATURA, RolUsuario.ADMINISTRATIVO).forEach { rol ->
            assertTrue(
                AccesoporRol.puedeVerExpediente(
                    usuario("22-2", rol, "CESFAM"),
                    cesfam
                )
            )
            assertFalse(
                AccesoporRol.puedeVerExpediente(
                    usuario("22-2", rol, "CESFAM"),
                    cecosf
                )
            )
            assertFalse(
                AccesoporRol.puedeVerExpediente(
                    usuario("22-2", rol),
                    cesfam
                )
            )
        }
    }

    @Test
    fun rrhhPuedeVerOtrosExpedientesPeroTiNo() {
        assertTrue(
            AccesoporRol.puedeVerExpediente(
                usuario("33-3", RolUsuario.RECURSOS_HUMANOS),
                cecosf
            )
        )
        assertFalse(
            AccesoporRol.puedeVerExpediente(
                usuario("44-4", RolUsuario.TI_CIBERSEGURIDAD),
                cecosf
            )
        )
        assertFalse(
            AccesoporRol.puedeVerExpediente(
                usuario("55-5", RolUsuario.ADMINISTRADOR_SISTEMA),
                cecosf
            )
        )
    }

    @Test
    fun administradorDelSistemaNoPuedeVerNiExpedientesNiDocumentosOrdinarios() {
        val administrador = usuario("55-5", RolUsuario.ADMINISTRADOR_SISTEMA)
        val documento = Documento(
            id = 2,
            funcionarioId = cesfam.id,
            usuarioCargaId = 22,
            fechaCarga = "2026-11-11",
            estado = "Vigente",
            clasificacion = EspecificacionDocumento.Laboral("Contrato")
        )

        assertFalse(AccesoporRol.puedeVerExpediente(administrador, cesfam))
        assertFalse(AccesoporRol.puedeVerDocumento(administrador, documento, cesfam))
    }

    @Test
    fun documentoSensibleSoloLoVeElTitularYRecursosHumanos() {
        val licencia = Documento(
            id = 1,
            funcionarioId = cesfam.id,
            usuarioCargaId = 2,
            fechaCarga = "2026-11-11",
            estado = "Vigente",
            clasificacion = EspecificacionDocumento.Laboral("Licencia médica")
        )

        assertTrue(
            AccesoporRol.puedeVerDocumento(
                usuario("12.345.678-9", RolUsuario.FUNCIONARIO),
                licencia,
                cesfam
            )
        )
        assertTrue(
            AccesoporRol.puedeVerDocumento(
                usuario("33-3", RolUsuario.RECURSOS_HUMANOS),
                licencia,
                cesfam
            )
        )
        assertFalse(
            AccesoporRol.puedeVerDocumento(
                usuario("22-2", RolUsuario.JEFATURA, "CESFAM"),
                licencia,
                cesfam
            )
        )
        assertFalse(
            AccesoporRol.puedeVerDocumento(
                usuario("55-5", RolUsuario.ADMINISTRADOR_SISTEMA),
                licencia,
                cesfam
            )
        )
    }

    private fun usuario(
        rut: String,
        rol: RolUsuario,
        centro: String? = null
    ) = Usuario(
        id = 1,
        nombre = "Cuenta de prueba",
        rut = rut,
        rol = rol,
        activo = true,
        centroAsignado = centro
    )
}
