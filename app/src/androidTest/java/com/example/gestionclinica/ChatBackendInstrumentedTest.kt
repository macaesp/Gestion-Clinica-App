package com.example.gestionclinica

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gestionclinica.network.*
import com.example.gestionclinica.repository.ChatRepository
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID

// Ejecutar solo contra el servidor aislado con cuentas de prueba, nunca con cuentas reales.
@RunWith(AndroidJUnit4::class)
class ChatBackendInstrumentedTest {
    @Test fun dosSesionesAndroidIntercambianMensajesPorSpringBoot() = runBlocking {
        val url=InstrumentationRegistry.getArguments().getString("chatBackendUrl")
        assumeTrue("Se requiere el backend aislado de pruebas",url != null)
        val repository=ChatRepository(Retrofit.Builder().baseUrl(url!!)
            .addConverterFactory(GsonConverterFactory.create()).build().create(ChatApi::class.java))
        val a=repository.login("chat-test-a","PruebaChat123!")
        val b=repository.login("chat-test-b","PruebaChat123!")
        val c=repository.login("chat-test-c","PruebaChat123!")
        try {
            assertTrue(repository.contacts(a).any { it.id==b.userId })
            val request=ChatSend(UUID.randomUUID().toString(),"Hola desde Android")
            val sent=repository.send(a,b.userId,request)
            assertEquals(sent.id,repository.send(a,b.userId,request).id)
            assertTrue(repository.messages(b,a.userId,0).any { it.id==sent.id && it.texto==request.texto })
            val reply=repository.send(b,a.userId,ChatSend(UUID.randomUUID().toString(),"Recibido"))
            assertTrue(repository.messages(a,b.userId,sent.id).any { it.id==reply.id })
            assertTrue(repository.messages(c,a.userId,0).isEmpty())
        } finally {
            repository.logout(a); repository.logout(b); repository.logout(c)
        }
    }
}
