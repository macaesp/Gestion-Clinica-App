package com.example.gestionclinica.network

import retrofit2.http.GET

interface FuncionariosApiService {
    @GET("funcionarios")
    suspend fun obtenerFuncionarios(): List<FuncionarioDto>
}
