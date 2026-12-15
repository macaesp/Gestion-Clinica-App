package com.example.gestionclinica

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.ui.screens.SolicitudesCambioScreen
import com.example.gestionclinica.ui.theme.GestionClinicaTheme
import com.example.gestionclinica.viewmodel.SolicitudCambioViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SolicitudesPantallaInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun recursosHumanosVePantallaVaciaYPuedeVolver() = comprobarPantalla(RolUsuario.RECURSOS_HUMANOS)
    @Test fun funcionarioVeSusSolicitudesYPuedeVolver() = comprobarPantalla(RolUsuario.FUNCIONARIO)

    private fun comprobarPantalla(rol: RolUsuario) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        val store = ViewModelStore()
        lateinit var vm: SolicitudCambioViewModel
        var regreso = false
        try {
            compose.runOnUiThread {
                vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                        SolicitudCambioViewModel(app, db) as T
                })[SolicitudCambioViewModel::class.java]
            }
            compose.setContent {
                GestionClinicaTheme {
                    SolicitudesCambioScreen(Usuario(999, "Prueba", "prueba", rol, true), vm,
                        emptyList(), emptyList(), onVolver = { regreso = true }, onCorregir = {})
                }
            }
            compose.onNodeWithText("Cambios de documentos sujetos a revisión").assertIsDisplayed()
            compose.onNodeWithText("No tienes solicitudes de cambio.").assertIsDisplayed()
            if (rol == RolUsuario.RECURSOS_HUMANOS) {
                compose.onNodeWithText("No hay solicitudes pendientes para revisar.").assertIsDisplayed()
            } else {
                compose.onNodeWithText("Pendientes de revisión").assertDoesNotExist()
            }
            compose.onNodeWithContentDescription("Volver").performClick()
            compose.runOnIdle { assertTrue(regreso) }
        } finally {
            compose.runOnUiThread { store.clear() }
            db.close()
        }
    }
}