package com.example.gestionclinica

import com.example.gestionclinica.network.FuncionariosApiService
import com.example.gestionclinica.repository.FuncionariosRemotosRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class FuncionariosApiTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: FuncionariosRemotosRepository
    private val registro = """{"id":1,"rut":"12.345.678-9","nombre":" Ana ","centroSalud":"CESFAM","cargo":"Enfermera","estado":"Activo"}"""
    @Before fun preparar() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build()
            .create(FuncionariosApiService::class.java)
        repository = FuncionariosRemotosRepository(api)
    }
    @After fun cerrar() { server.shutdown() }

    @Test fun getConvierteJsonYRecortaNombre() = runTest {
        server.enqueue(MockResponse().setBody("[$registro]"))
        val resultado = repository.obtener()
        assertEquals("Ana", resultado.single().nombre)
        assertEquals("", resultado.single().profesion)
        val solicitud = server.takeRequest()
        assertEquals("GET", solicitud.method)
        assertEquals("/funcionarios", solicitud.path)
    }
    @Test fun listaVaciaEsRespuestaValida() = runTest {
        server.enqueue(MockResponse().setBody("[]"))
        assertTrue(repository.obtener().isEmpty())
    }
    @Test fun rechazaCamposObligatoriosAusentes() = runTest {
        server.enqueue(MockResponse().setBody("[{\"id\":1}]"))
        try { repository.obtener(); fail("Debía rechazar JSON incompleto") }
        catch (e: IllegalArgumentException) { assertTrue(e.message!!.contains("incompleta")) }
    }
    @Test fun rechazaIdsDuplicados() = runTest {
        server.enqueue(MockResponse().setBody("[$registro,$registro]"))
        try { repository.obtener(); fail("Debía rechazar IDs repetidos") }
        catch (e: IllegalArgumentException) { assertTrue(e.message!!.contains("repetidos")) }
    }
    @Test fun errorHttpSePropagaAlViewModel() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        try { repository.obtener(); fail("Debía fallar HTTP 503") }
        catch (e: HttpException) { assertEquals(503, e.code()) }
    }
}
