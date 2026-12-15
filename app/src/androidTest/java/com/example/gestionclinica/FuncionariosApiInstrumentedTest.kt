package com.example.gestionclinica

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gestionclinica.ui.screens.FuncionariosRemotosPanel
import com.example.gestionclinica.ui.theme.GestionClinicaTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FuncionariosApiInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun consultaSpringBootYMuestraDirectorio() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveApi") == "true")
        compose.setContent {
            GestionClinicaTheme { FuncionariosRemotosPanel(filtrar = { it }) }
        }
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("Actualizar lista").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("3 funcionario(s)").assertExists()
        compose.onNodeWithText("Actualizar lista").performClick()
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("3 funcionario(s)").fetchSemanticsNodes().isNotEmpty()
        }
    }
}