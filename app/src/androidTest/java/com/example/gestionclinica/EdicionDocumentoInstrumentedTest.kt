package com.example.gestionclinica

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gestionclinica.data.*
import com.example.gestionclinica.model.*
import com.example.gestionclinica.ui.screens.RegistroDocumentoScreen
import com.example.gestionclinica.ui.theme.GestionClinicaTheme
import com.example.gestionclinica.viewmodel.DocumentoViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EdicionDocumentoInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun guardarCambiosDesdeFormularioConservaIdYRegistraVersionEHistorial() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        val store = ViewModelStore()
        val original = Documento(71, 14, 22, "2026-12-01", "Vigente",
            EspecificacionDocumento.Laboral("Contrato original"))
        runBlocking { db.documentoDao().insertar(original.toEntity()) }
        var completado = false
        lateinit var vm: DocumentoViewModel
        try {
            compose.runOnUiThread {
                vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                        DocumentoViewModel(app, db) as T
                })[DocumentoViewModel::class.java]
                vm.establecerAutorizacion(Usuario(33, "Revisor", "test", RolUsuario.RECURSOS_HUMANOS, true),
                    listOf(Funcionario(14, "test", "Funcionario", "CESFAM", "Enfermero", "Enfermería",
                        "Planta", "2026-01-01", "Activo", "Activo")))
                vm.prepararEdicion(original)
            }
            compose.setContent {
                GestionClinicaTheme {
                    RegistroDocumentoScreen(vm, 33, edicionDirectaRecursosHumanos = true,
                        onDocumentoGuardado = { completado = true },
                        onEdicionDirectaGuardada = vm::guardarEdicionDirecta)
                }
            }
            compose.onNodeWithText("Contrato original").performScrollTo().performTextReplacement("Contrato corregido")
            compose.onNodeWithText("Guardar cambios").performScrollTo().performClick()
            compose.waitUntil(15000) { completado }
            runBlocking {
                val documentos = db.documentoDao().observarTodos().first()
                assertEquals(1, documentos.size)
                assertEquals(71, documentos.single().id)
                assertEquals("Contrato corregido", (documentos.single().toModel().clasificacion as EspecificacionDocumento.Laboral).subtipo)
                assertEquals(1, db.versionDocumentoDao().listarPorDocumento(71).size)
                val historial = db.trazabilidadDao().observarTodos().first()
                assertEquals(1, historial.size)
                assertEquals("EDICIÓN DIRECTA RR. HH.", historial.single().accionRealizada)
            }
        } finally {
            compose.runOnUiThread { store.clear() }
            db.close()
        }
    }
}
