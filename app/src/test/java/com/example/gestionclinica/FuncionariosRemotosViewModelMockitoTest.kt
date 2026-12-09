package com.example.gestionclinica

import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.repository.ConsultaFuncionarios
import com.example.gestionclinica.viewmodel.FuncionariosRemotosViewModel
import com.example.gestionclinica.viewmodel.FuncionariosUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class FuncionariosRemotosViewModelMockitoTest {

    private val dispatcher = StandardTestDispatcher()

    // 1. Creamos el Mock de la interfaz del repositorio con Mockito
    private val repositoryMock: ConsultaFuncionarios = mock()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pasaDeCargandoADatosUsandoMockito() = runTest(dispatcher) {
        val listaSimulada = listOf(
            Funcionario(
                id = 1,
                rut = "12.345.678-9",
                nombre = "Ana María",
                centroSalud = "CESFAM",
                cargo = "Enfermera",
                profesion = "Enfermería",
                tipoContrato = "Planta",
                fechaIngreso = "2024-01-01",
                situacionContractual = "Vigente",
                estado = "Activo"
            )
        )

        // 2. Programamos la respuesta del Mock usando Mockito (whenever / doReturn)
        whenever(repositoryMock.obtener()).doReturn(listaSimulada)

        // Instanciamos el ViewModel con el repositorio mockeado
        val vm = FuncionariosRemotosViewModel(repositoryMock)

        advanceUntilIdle()

        // 3. Verificamos con assert que el Estado coincida con la lista del Mock
        assertEquals(FuncionariosUiState.Datos(listaSimulada), vm.uiState.value)
    }
}
