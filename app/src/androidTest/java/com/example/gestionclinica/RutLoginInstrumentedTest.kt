package com.example.gestionclinica

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gestionclinica.ui.screens.LoginScreen
import com.example.gestionclinica.ui.theme.GestionClinicaTheme
import org.junit.Rule
import org.junit.Test

class RutLoginInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun separaElVerificadorYPermiteCorregirlo() {
        compose.setContent { GestionClinicaTheme { LoginScreen(viewModel()) {} } }
        val campo = compose.onNodeWithText("RUT")
        campo.performTextInput("222222222")
        campo.assertTextContains("22222222-2")
        campo.performTextReplacement("abcK")
        campo.assertTextContains("")
        campo.performTextReplacement("22.22a2.222-k")
        campo.assertTextContains("2222222-2")
        compose.onNodeWithText("DV K").assertDoesNotExist()
        campo.performTextReplacement("22.222.222-K")
        campo.assertTextContains("22222222-K")
        campo.performTextClearance()
        campo.performTextInput("12345678")
        campo.assertTextContains("1234567-8")
    }
}
