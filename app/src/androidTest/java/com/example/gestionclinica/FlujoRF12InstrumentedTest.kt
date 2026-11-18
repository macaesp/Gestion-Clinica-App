package com.example.gestionclinica

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.data.DocumentoEntity
import com.example.gestionclinica.data.toEntity
import com.example.gestionclinica.data.toModel
import com.example.gestionclinica.data.toDocumento
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.EspecificacionDocumento
import com.example.gestionclinica.repository.EstadoSolicitudCambio
import com.example.gestionclinica.repository.SolicitudCambioRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlujoRF12InstrumentedTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: SolicitudCambioRepository

    @Before
    fun crearBaseEnMemoria() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = SolicitudCambioRepository(database)
    }

    @After
    fun cerrarBase() {
        database.close()
    }

    @Test
    fun pendienteNoTocaDocumentoYAprobacionConservaVersion() = runBlocking {
        val original = documento("Contrato antiguo")
        database.documentoDao().insertar(original.toEntity())
        val propuesta = original.copy(
            clasificacion = EspecificacionDocumento.Laboral("Contrato actualizado")
        )

        val idSolicitud = repository.crear(
            documentoId = original.id,
            solicitanteId = 22,
            motivo = "Actualizar contrato",
            camposAfectados = listOf("subtipo Laboral"),
            propuesta = propuesta
        ).toInt()

        assertEquals("Contrato antiguo", database.documentoDao().buscarPorId(original.id)
            ?.toModel()?.clasificacion?.let { (it as EspecificacionDocumento.Laboral).subtipo })
        assertEquals(
            EstadoSolicitudCambio.PENDIENTE.name,
            database.solicitudCambioDao().buscarPorId(idSolicitud)?.estado
        )
        assertFalse(repository.aprobar(idSolicitud, 22, ""))
        assertTrue(repository.aprobar(idSolicitud, 33, "Aprobado"))

        val actualizado = database.documentoDao().buscarPorId(original.id)!!.toModel()
        assertEquals("Contrato actualizado", (actualizado.clasificacion as EspecificacionDocumento.Laboral).subtipo)
        val versionAnterior = database.versionDocumentoDao().listarPorDocumento(original.id).single()
        assertEquals(1, versionAnterior.numeroVersion)
        assertEquals("Contrato antiguo", (versionAnterior.contenido.toDocumento(original.id)
            .clasificacion as EspecificacionDocumento.Laboral).subtipo)
        assertEquals(
            EstadoSolicitudCambio.APROBADA.name,
            database.solicitudCambioDao().buscarPorId(idSolicitud)?.estado
        )
    }

    @Test
    fun rechazoMantieneDocumentoYReenvioConservaAmbasSolicitudes() = runBlocking {
        val original = documento("Contrato vigente")
        database.documentoDao().insertar(original.toEntity())
        val propuesta = original.copy(
            clasificacion = EspecificacionDocumento.Laboral("Contrato propuesto")
        )
        val primero = repository.crear(
            original.id, 22, "Corregir anexo", listOf("subtipo Laboral"), propuesta
        ).toInt()

        assertTrue(repository.rechazar(primero, 33, "Falta respaldo"))
        assertEquals(
            "Contrato vigente",
            (database.documentoDao().buscarPorId(original.id)!!.toModel().clasificacion
                as EspecificacionDocumento.Laboral).subtipo
        )

        val corregida = original.copy(
            clasificacion = EspecificacionDocumento.Laboral("Contrato corregido con respaldo")
        )
        val segundo = repository.crear(
            documentoId = original.id,
            solicitanteId = 22,
            motivo = "Adjunto respaldo solicitado",
            camposAfectados = listOf("subtipo Laboral"),
            propuesta = corregida,
            solicitudAnteriorId = primero
        ).toInt()

        assertNotEquals(primero, segundo)
        val solicitudes = database.solicitudCambioDao().observarTodas().first()
        assertEquals(2, solicitudes.size)
        assertEquals(EstadoSolicitudCambio.RECHAZADA.name, solicitudes.first { it.id == primero }.estado)
        assertEquals(primero, solicitudes.first { it.id == segundo }.solicitudAnteriorId)
    }

    @Test
    fun edicionDirectaDeRRHHActualizaVigenciaCierraPendienteYGuardaVersion() = runBlocking {
        val original = documento("Contrato original").copy(estado = "Pendiente")
        database.documentoDao().insertar(original.toEntity())
        val propuestaRF12 = original.copy(
            clasificacion = EspecificacionDocumento.Laboral("Propuesta desactualizada")
        )
        val solicitudId = repository.crear(
            documentoId = original.id,
            solicitanteId = 22,
            motivo = "Actualizar datos",
            camposAfectados = listOf("datos del documento"),
            propuesta = propuestaRF12
        ).toInt()
        val actualizacionRRHH = original.copy(
            estado = "Vigente",
            clasificacion = EspecificacionDocumento.Laboral("Contrato validado por RR. HH.")
        )

        assertTrue(
            repository.actualizarDirectamentePorRecursosHumanos(
                documentoId = original.id,
                usuarioId = 33,
                propuesta = actualizacionRRHH,
                camposAfectados = listOf("datos del documento", "estado (Pendiente → Vigente)")
            )
        )

        val guardado = database.documentoDao().buscarPorId(original.id)!!.toModel()
        assertEquals("Vigente", guardado.estado)
        assertEquals(
            "Contrato validado por RR. HH.",
            (guardado.clasificacion as EspecificacionDocumento.Laboral).subtipo
        )
        assertEquals(
            EstadoSolicitudCambio.CERRADA_DIRECTAMENTE.name,
            database.solicitudCambioDao().buscarPorId(solicitudId)?.estado
        )
        assertFalse(repository.aprobar(solicitudId, 44, "aprobación obsoleta"))

        val version = database.versionDocumentoDao().listarPorDocumento(original.id).single()
        assertEquals(null, version.solicitudId)
        assertEquals("Pendiente", version.contenido.estado)
        assertEquals(
            "Contrato original",
            (version.contenido.toDocumento(original.id).clasificacion as EspecificacionDocumento.Laboral).subtipo
        )
    }

    private fun documento(subtipo: String) = Documento(
        id = 71,
        funcionarioId = 14,
        usuarioCargaId = 22,
        fechaCarga = "2026-11-12",
        estado = "Vigente",
        clasificacion = EspecificacionDocumento.Laboral(subtipo)
    )
}
