package com.example.gestionclinica.repository

import com.example.gestionclinica.data.daos.UsuarioDao
import com.example.gestionclinica.data.toModel
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.network.AuthApi
import com.example.gestionclinica.network.LoginRequest
import com.example.gestionclinica.network.SyncAccount
import com.example.gestionclinica.network.RetrofitClient

class AuthRepository(private val dao: UsuarioDao, private val api: AuthApi = RetrofitClient.authApi) {
    private var token: String? = null
    suspend fun autenticar(rut: String, password: String): Usuario? {
        val perfil = api.login(LoginRequest(rut, password))
        if (!perfil.rut.equals(rut, ignoreCase = true)) return null
        token = perfil.token
        // Room conserva los ID que vinculan expedientes, centros y documentos en este equipo.
        val local = dao.buscarPorRut(rut) ?: dao.buscarPorRut(rut.replace("-", "")) ?: return null
        return local.takeIf { it.rol == perfil.rol }?.toModel()
    }

    suspend fun sincronizar(usuario: com.example.gestionclinica.data.UsuarioEntity) {
        val sesion = token ?: error("La sesión del administrador no está disponible")
        api.syncAccount("Bearer $sesion", SyncAccount(usuario.rut, usuario.nombre, usuario.rol, usuario.activo, usuario.passwordHash, usuario.salt))
    }
}
