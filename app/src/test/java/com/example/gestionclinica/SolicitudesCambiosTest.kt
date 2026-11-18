package com.example.gestionclinica

import com.example.gestionclinica.data.SolicitudCambioEntity
import com.example.gestionclinica.data.toEntity
import com.example.gestionclinica.data.toSnapshot
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.EspecificacionDocumento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.repository.EstadoSolicitudCambio
import com.example.gestionclinica.security.SolicitudesCambios
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolicitudesCambiosTest {
    private val funcionario = Funcionario(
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

    private val documento = Documento(
        id = 20,
        funcionarioId = funcionario.id,
        usuarioCargaId = 2,
        fechaCarga = "2026-11-12",
        estado = "Vigente",
        clasificacion = EspecificacionDocumento.Laboral("Contrato")
    )

    @Test
    fun funcionarioSoloSolicitaCambiosEnSusDocumentos() {
        val titular = usuario(1, "12.345.678-9", RolUsuario.FUNCIONARIO)
        val otro = usuario(3, "98.765.432-1", RolUsuario.FUNCIONARIO)
        assertTrue(SolicitudesCambios.puedeSolicitar(titular, documento, documento, funcionario))
        assertFalse(SolicitudesCambios.puedeSolicitar(otro, documento, documento, funcionario))
    }

    @Test
    fun administrativoYJefaturaSoloSolicitanEnSuCentroYNoEnDocumentosSensibles() {
        listOf(RolUsuario.ADMINISTRATIVO, RolUsuario.JEFATURA).forEach { rol ->
            val autorizado = usuario(4, "44-4", rol, "CESFAM")
            val otroCentro = usuario(5, "55-5", rol, "CECOSF")
            assertTrue(SolicitudesCambios.puedeSolicitar(autorizado, documento, documento, funcionario))
            assertFalse(SolicitudesCambios.puedeSolicitar(otroCentro, documento, documento, funcionario))
            assertFalse(
                SolicitudesCambios.puedeSolicitar(
                    autorizado,
                    documento.copy(clasificacion = EspecificacionDocumento.Laboral("Licencia médica")),
                    documento.copy(clasificacion = EspecificacionDocumento.Laboral("Licencia médica")),
                    funcionario
                )
            )
        }
    }

    @Test
    fun soloJefaturaDelCentroORrhhRevisaYNoPuedeAprobarSuPropiaSolicitud() {
        val solicitud = solicitud(documento)
        val jefatura = usuario(4, "44-4", RolUsuario.JEFATURA, "CESFAM")
        val fueraDelCentro = usuario(5, "55-5", RolUsuario.JEFATURA, "CECOSF")
        val rrhh = usuario(6, "66-6", RolUsuario.RECURSOS_HUMANOS)

        assertTrue(SolicitudesCambios.puedeRevisar(jefatura, solicitud, documento, funcionario))
        assertFalse(SolicitudesCambios.puedeRevisar(fueraDelCentro, solicitud, documento, funcionario))
        assertTrue(SolicitudesCambios.puedeRevisar(rrhh, solicitud, documento, funcionario))
        assertFalse(
            SolicitudesCambios.puedeRevisar(
                usuario(2, "22-2", RolUsuario.RECURSOS_HUMANOS),
                solicitud,
                documento,
                funcionario
            )
        )
    }

    @Test
    fun jefaturaNoRevisaPropuestaSensiblePeroRrhhSi() {
        val sensible = documento.copy(
            clasificacion = EspecificacionDocumento.Laboral("Licencia médica")
        )
        val solicitud = solicitud(sensible)
        assertFalse(
            SolicitudesCambios.puedeRevisar(
                usuario(4, "44-4", RolUsuario.JEFATURA, "CESFAM"),
                solicitud,
                documento,
                funcionario
            )
        )
        assertTrue(
            SolicitudesCambios.puedeRevisar(
                usuario(6, "66-6", RolUsuario.RECURSOS_HUMANOS),
                solicitud,
                documento,
                funcionario
            )
        )
    }

    private fun solicitud(documento: Documento) = SolicitudCambioEntity(
        id = 1,
        documentoId = documento.id,
        solicitanteId = 2,
        fechaSolicitud = "2026-11-12 10:00:00",
        estado = EstadoSolicitudCambio.PENDIENTE.name,
        motivo = "Corregir documento",
        camposAfectados = "datos del documento",
        propuesta = documento.toEntity().toSnapshot()
    )

    private fun usuario(id: Int, rut: String, rol: RolUsuario, centro: String? = null) =
        Usuario(id, "Cuenta $id", rut, rol, true, centro)
}
