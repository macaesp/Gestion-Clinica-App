package com.example.gestionclinica.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.UsuarioDao
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import kotlinx.coroutines.launch

class AuthViewModel(private val usuarioDao: UsuarioDao) : ViewModel() {
    var rut by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var errorLogin by mutableStateOf<String?>(null)
        private set
    var usuarioActual by mutableStateOf<Usuario?>(null)
        private set

    init {
        viewModelScope.launch {
            if (usuarioDao.obtenerUsuarioPorRut("11-1") == null) {
                usuarioDao.insertarUsuario(Usuario(nombre = "Admin RRHH", rut = "11-1", rol = RolUsuario.RECURSOS_HUMANOS, activo = true))
                usuarioDao.insertarUsuario(Usuario(nombre = "Funcionario", rut = "22-2", rol = RolUsuario.FUNCIONARIO, activo = true))
                usuarioDao.insertarUsuario(Usuario(nombre = "Soporte TI", rut = "44-4", rol = RolUsuario.TI_CIBERSEGURIDAD, activo = true))
            }
        }
    }

    fun cambiarRut(valor: String) { rut = valor; errorLogin = null }
    fun cambiarPassword(valor: String) { password = valor; errorLogin = null }

    fun login(onExito: () -> Unit) {
        viewModelScope.launch {
            val user = usuarioDao.obtenerUsuarioPorRut(rut)
            if (user != null && password == "123") {
                if (!user.activo) {
                    errorLogin = "Usuario inactivo"
                } else {
                    usuarioActual = user
                    onExito()
                }
            } else {
                errorLogin = "RUT o contraseña incorrectos"
            }
        }
    }

    fun logout() {
        usuarioActual = null
        rut = ""
        password = ""
    }
}