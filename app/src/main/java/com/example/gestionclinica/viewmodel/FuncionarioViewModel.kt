package com.example.gestionclinica.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.FuncionarioDao
import com.example.gestionclinica.model.Funcionario
import kotlinx.coroutines.launch

class FuncionarioViewModel(private val funcionarioDao: FuncionarioDao) : ViewModel() {
    val funcionarios = mutableStateListOf<Funcionario>()
    var funcionarioSeleccionado by mutableStateOf<Funcionario?>(null)
        private set

    init {
        cargarFuncionarios()
    }

    fun cargarFuncionarios() {
        viewModelScope.launch {
            var lista = funcionarioDao.obtenerTodos()
            if (lista.isEmpty()) {
                funcionarioDao.insertarFuncionario(Funcionario(rut = "12.345.678-9", nombre = "Juan Pérez", centroSalud = "CESFAM Central", cargo = "Enfermero", profesion = "Enfermería", tipoContrato = "Plazo Fijo", fechaIngreso = "2024-01-15", situacionContractual = "Activo", estado = "Vigente"))
                lista = funcionarioDao.obtenerTodos()
            }
            funcionarios.clear()
            funcionarios.addAll(lista)
        }
    }

    fun seleccionarFuncionario(funcionario: Funcionario) {
        funcionarioSeleccionado = funcionario
    }
}