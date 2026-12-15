package com.example.gestionclinica

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.gestionclinica.model.*
import com.example.gestionclinica.network.*
import com.example.gestionclinica.repository.ChatGateway
import com.example.gestionclinica.ui.screens.ChatPanel
import com.example.gestionclinica.ui.theme.GestionClinicaTheme
import com.example.gestionclinica.viewmodel.ChatViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatScreenInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    @Test fun abreConversacionMuestraRespuestaYPermiteEnviar() = probarChat(true)
    @Test fun consultaEnLineaSinBuscador() = probarChat(false)

    private fun probarChat(permitirBusqueda: Boolean) {
        val fake=object: ChatGateway {
            override suspend fun login(rut:String,password:String)=ChatSession("fixture",1,"Cuenta uno")
            override suspend fun contacts(session:ChatSession)=listOf(ChatContact(2,"Cuenta dos","FUNCIONARIO"))
            override suspend fun messages(session:ChatSession,peer:Long,after:Long)=
                listOf(ChatMessage(1,2,1,"incoming","Hola, te leo","2026-12-09T12:00:00Z")).filter {it.id>after}
            override suspend fun send(session:ChatSession,peer:Long,request:ChatSend)=
                ChatMessage(2,1,2,request.clientId,request.texto,"2026-12-09T12:01:00Z")
            override suspend fun logout(session:ChatSession) {}
        }
        compose.setContent {
            GestionClinicaTheme {
                ChatPanel(Usuario(999,"Cuenta uno","chat-test-a",RolUsuario.FUNCIONARIO,true),
                    permitirBusqueda = permitirBusqueda, vm=androidx.lifecycle.viewmodel.compose.viewModel { ChatViewModel(fake) })
            }
        }
        compose.onNodeWithContentDescription("Buscar contactos").assertDoesNotExist()
        compose.onNodeWithText("Contraseña").performTextInput("clave de prueba")
        compose.onNodeWithText("Entrar al chat").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Abrir conversación").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Buscar por nombre o rol").assertDoesNotExist()
        if (permitirBusqueda) {
            compose.onNodeWithContentDescription("Buscar contactos").performClick()
            compose.onNodeWithText("Buscar por nombre o rol").performTextInput("inexistente")
            compose.onNodeWithText("Abrir conversación").assertDoesNotExist()
            compose.onNodeWithContentDescription("Cerrar búsqueda").performClick()
        } else {
            compose.onNodeWithContentDescription("Buscar contactos").assertDoesNotExist()
        }
        compose.onNodeWithText("Abrir conversación").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Hola, te leo").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Escribe un mensaje").performTextInput("Hola de vuelta")
        compose.onNodeWithText("Enviar").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Hola de vuelta").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Tú · Guardado").assertExists()
    }
}
