package com.example.gestionclinica.repository

import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.network.FuncionariosApiService

fun interface ConsultaFuncionarios {
    suspend fun obtener(): List<Funcionario>
}

class FuncionariosRemotosRepository(private val api: FuncionariosApiService) : ConsultaFuncionarios {
    override suspend fun obtener(): List<Funcionario> {
        val funcionarios = api.obtenerFuncionarios().map { it.aFuncionario() }
        require(funcionarios.map { it.id }.distinct().size == funcionarios.size) {
            "La API devolvió identificadores repetidos"
        }
        return funcionarios
    }
}
