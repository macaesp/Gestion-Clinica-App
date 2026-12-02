package com.example.gestionclinica

import com.example.gestionclinica.repository.ConsultaFuncionarios
import com.example.gestionclinica.viewmodel.FuncionariosRemotosViewModel
import com.example.gestionclinica.viewmodel.FuncionariosUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class FuncionariosRemotosViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun preparar() { Dispatchers.setMain(dispatcher) }
    @After fun cerrar() { Dispatchers.resetMain() }

    @Test fun pasaDeCargandoADatos() = runTest(dispatcher) {
        val vm = FuncionariosRemotosViewModel(ConsultaFuncionarios { emptyList() })
        assertEquals(FuncionariosUiState.Cargando, vm.uiState.value)
        advanceUntilIdle()
        assertEquals(FuncionariosUiState.Datos(emptyList()), vm.uiState.value)
    }
    @Test fun permiteReintentarDespuesDeError() = runTest(dispatcher) {
        var falla = true
        val vm = FuncionariosRemotosViewModel(ConsultaFuncionarios {
            if (falla) throw IOException("Sin conexión")
            emptyList()
        })
        advanceUntilIdle()
        assertTrue(vm.uiState.value is FuncionariosUiState.Error)
        falla = false
        vm.cargar()
        assertEquals(FuncionariosUiState.Cargando, vm.uiState.value)
        advanceUntilIdle()
        assertTrue(vm.uiState.value is FuncionariosUiState.Datos)
    }
    @Test fun evitaSolicitudesSimultaneas() = runTest(dispatcher) {
        var llamadas = 0
        val vm = FuncionariosRemotosViewModel(ConsultaFuncionarios { llamadas++; emptyList() })
        vm.cargar()
        vm.cargar()
        advanceUntilIdle()
        assertEquals(1, llamadas)
    }
}
