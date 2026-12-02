package com.example.gestionclinica.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.network.RetrofitClient
import com.example.gestionclinica.repository.ConsultaFuncionarios
import com.example.gestionclinica.repository.FuncionariosRemotosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface FuncionariosUiState {
    data object Cargando : FuncionariosUiState
    data class Datos(val funcionarios: List<Funcionario>) : FuncionariosUiState
    data class Error(val mensaje: String) : FuncionariosUiState
}

class FuncionariosRemotosViewModel(
    private val repository: ConsultaFuncionarios = FuncionariosRemotosRepository(RetrofitClient.funcionariosApi)
) : ViewModel() {
    private val _uiState = MutableStateFlow<FuncionariosUiState>(FuncionariosUiState.Cargando)
    val uiState = _uiState.asStateFlow()
    private var carga: Job? = null

    init { cargar() }

    fun cargar() {
        if (carga?.isActive == true) return
        _uiState.value = FuncionariosUiState.Cargando
        carga = viewModelScope.launch {
            try {
                _uiState.value = FuncionariosUiState.Datos(repository.obtener())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = FuncionariosUiState.Error(
                    "No se pudieron cargar los funcionarios. Comprueba la conexión y que el servicio de prueba esté iniciado.")
            }
        }
    }
}
