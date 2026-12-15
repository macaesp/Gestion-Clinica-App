package com.example.gestionclinica

import com.example.gestionclinica.network.*
import com.example.gestionclinica.repository.ChatGateway
import com.example.gestionclinica.viewmodel.ChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.io.IOException
import retrofit2.HttpException
import retrofit2.Response
import okhttp3.ResponseBody.Companion.toResponseBody

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun prepare() { Dispatchers.setMain(dispatcher) }
    @After fun close() { Dispatchers.resetMain() }
    private class Fake : ChatGateway {
        val contact = ChatContact(2,"Cuenta dos","FUNCIONARIO")
        val requests = mutableListOf<ChatSend>()
        var failSend = false
        var expired = false
        var incoming = listOf<ChatMessage>()
        override suspend fun login(rut: String,password: String) = ChatSession("test",1,"Cuenta uno")
        override suspend fun contacts(session: ChatSession): List<ChatContact> {
            if (expired) throw HttpException(Response.error<Unit>(401,"".toResponseBody()))
            return listOf(contact)
        }
        override suspend fun messages(session: ChatSession,peer: Long,after: Long) = incoming.filter { it.id > after }
        override suspend fun send(session: ChatSession,peer: Long,request: ChatSend): ChatMessage {
            requests += request
            if (failSend) throw IOException("Respuesta perdida")
            return ChatMessage(4,1,peer,request.clientId,request.texto,"2026-12-09T12:00:00Z")
        }
        override suspend fun logout(session: ChatSession) {}
    }
    @Test fun recibeMensajesSinDuplicarAlActualizar() = runTest(dispatcher) {
        val fake=Fake(); val vm=ChatViewModel(fake)
        vm.login("test","clave"); advanceUntilIdle()
        vm.select(fake.contact)
        fake.incoming=listOf(ChatMessage(1,2,1,"id","Hola","2026-12-09T12:00:00Z"))
        vm.refresh(); vm.refresh()
        assertEquals(1,vm.state.value.messages.size)
        assertEquals("Hola",vm.state.value.messages.single().texto)
    }
    @Test fun reintentoConservaIdentificadorYBorradorHastaConfirmacion() = runTest(dispatcher) {
        val fake=Fake(); val vm=ChatViewModel(fake)
        vm.login("test","clave"); advanceUntilIdle(); vm.select(fake.contact)
        vm.draft("Hola"); fake.failSend=true; vm.send(); advanceUntilIdle()
        assertEquals("Hola",vm.state.value.draft); assertNotNull(vm.state.value.error)
        fake.failSend=false; vm.send(); advanceUntilIdle()
        assertEquals(fake.requests[0].clientId,fake.requests[1].clientId)
        assertEquals("",vm.state.value.draft); assertEquals(1,vm.state.value.messages.size)
    }
    @Test fun sesionExpiradaEliminaMensajesYExigeAutenticacion() = runTest(dispatcher) {
        val fake=Fake(); val vm=ChatViewModel(fake)
        vm.login("test","clave"); advanceUntilIdle(); vm.select(fake.contact)
        vm.draft("Borrador privado")
        fake.expired=true; vm.refresh()
        assertFalse(vm.state.value.connected)
        assertTrue(vm.state.value.messages.isEmpty()); assertEquals("",vm.state.value.draft)
    }
    @Test fun noEnviaVaciosYCerrarLimpiaLaConversacion() = runTest(dispatcher) {
        val fake=Fake(); val vm=ChatViewModel(fake)
        vm.login("test","clave"); advanceUntilIdle(); vm.select(fake.contact)
        vm.draft("  "); vm.send(); advanceUntilIdle(); assertTrue(fake.requests.isEmpty())
        vm.disconnect(); advanceUntilIdle()
        assertFalse(vm.state.value.connected); assertNull(vm.state.value.peer)
    }
}
