package com.example.gestionclinica.network

import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequest(val rut: String, val password: String)
data class LoginProfile(val rut: String, val rol: String)

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginProfile
}
