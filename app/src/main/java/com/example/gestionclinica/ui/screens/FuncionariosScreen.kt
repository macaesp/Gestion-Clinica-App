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

    // 1. Variables de estado para el buscador
    var busqueda by mutableStateOf("")
        private set

    // 2. Lista calculada que filtra automáticamente según la búsqueda
    val funcionariosFiltrados: List<Funcionario>
        get() = if (busqueda.isBlank()) {
            funcionarios
        } else {
            funcionarios.filter {
                it.nombre.contains(busqueda, ignoreCase = true) ||
                        it.rut.contains(busqueda, ignoreCase = true) ||
                        it.cargo.contains(busqueda, ignoreCase = true)
            }
        }

    init {
        cargarFuncionarios()
    }

    // 3. Función para que la UI actualice el texto del buscador
    fun cambiarBusqueda(texto: String) {
        busqueda = texto
    }

    fun cargarFuncionarios() {
        viewModelScope.launch {
            var lista = funcionarioDao.obtenerTodos()
            if (lista.isEmpty()) {
                // Datos de prueba iniciales
                funcionarioDao.insertarFuncionario(Funcionario(rut = "12.345.678-9", nombre = "Juan Pérez", centroSalud = "CESFAM Central", cargo = "Enfermero", profesion = "Enfermería", tipoContrato = "Plazo Fijo", fechaIngreso = "2024-01-15", situacionContractual = "Activo", estado = "Vigente"))
                funcionarioDao.insertarFuncionario(Funcionario(rut = "19.876.543-2", nombre = "Ana Silva", centroSalud = "CECOSF Norte", cargo = "Médico General", profesion = "Medicina", tipoContrato = "Honorarios", fechaIngreso = "2023-05-10", situacionContractual = "Activo", estado = "Vigente"))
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