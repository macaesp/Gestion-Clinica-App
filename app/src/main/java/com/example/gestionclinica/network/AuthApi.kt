package com.example.gestionclinica.network

import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequest(val rut: String, val password: String)
data class LoginProfile(val token: String, val userId: Long, val nombre: String, val rut: String, val rol: String)
data class SyncAccount(val rut: String, val nombre: String, val rol: String, val activo: Boolean, val passwordHash: String, val salt: String)

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginProfile
    @POST("auth/accounts")
    suspend fun syncAccount(@retrofit2.http.Header("Authorization") authorization: String, @Body account: SyncAccount)
}
