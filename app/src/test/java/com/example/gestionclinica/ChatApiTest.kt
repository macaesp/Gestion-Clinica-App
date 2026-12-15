package com.example.gestionclinica

import com.example.gestionclinica.network.*
import com.example.gestionclinica.repository.ChatRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test
import org.junit.Assert.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ChatApiTest {
    @Test fun loginYMensajesUsanContratoYTokenDelServidor() = runTest {
        val server=MockWebServer(); server.start()
        try {
            val repo=ChatRepository(Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create()).build().create(ChatApi::class.java))
            server.enqueue(MockResponse().setBody("""{"token":"token-test","userId":1,"nombre":"Uno"}"""))
            val session=repo.login("test","clave")
            assertEquals("/chat/session",server.takeRequest().path)
            server.enqueue(MockResponse().setBody("""[{"id":2,"nombre":"Dos","rol":"FUNCIONARIO"}]"""))
            assertEquals("Dos",repo.contacts(session).single().nombre)
            val contacts=server.takeRequest()
            assertEquals("Bearer token-test",contacts.getHeader("Authorization"))
            server.enqueue(MockResponse().setBody("""[{"id":5,"senderId":2,"recipientId":1,"clientId":"a","texto":"Hola","createdAt":"2026-12-09T12:00:00Z"}]"""))
            assertEquals("Hola",repo.messages(session,2,4).single().texto)
            assertEquals("/chat/contacts/2/messages?after=4",server.takeRequest().path)
        } finally { server.shutdown() }
    }
}
