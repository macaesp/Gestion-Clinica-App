package com.example.gestionclinica.repository

import com.example.gestionclinica.data.daos.UsuarioDao
import com.example.gestionclinica.data.toModel
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.network.AuthApi
import com.example.gestionclinica.network.LoginRequest
import com.example.gestionclinica.network.RetrofitClient

class AuthRepository(private val dao: UsuarioDao, private val api: AuthApi = RetrofitClient.authApi) {
    suspend fun autenticar(rut: String, password: String): Usuario? {
        val perfil = api.login(LoginRequest(rut, password))
        if (perfil.rut != rut) return null
        // Room conserva los ID que vinculan expedientes, centros y documentos en este equipo.
        val local = dao.buscarPorRut(rut) ?: dao.buscarPorRut(rut.replace("-", "")) ?: return null
        return local.takeIf { it.rol == perfil.rol }?.toModel()
    }
}
