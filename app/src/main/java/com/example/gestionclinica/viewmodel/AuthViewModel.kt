package com.example.gestionclinica.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.data.PasswordHasher
import com.example.gestionclinica.data.UsuarioEntity
import com.example.gestionclinica.data.toModel
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.security.ValidacionCuenta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).usuarioDao()
    private val funcionarioDao = AppDatabase.getInstance(application).funcionarioDao()

    private val authRepository = com.example.gestionclinica.repository.AuthRepository(dao)
    var errorRut by mutableStateOf(false)
        private set
    var errorPassword by mutableStateOf(false)
        private set

    var rut by mutableStateOf("")
        private set

    var password by mutableStateOf("")
        private set

    var errorLogin by mutableStateOf<String?>(null)
        private set

    var usuarioActual by mutableStateOf<Usuario?>(null)
        private set

    var funcionarioActualId by mutableStateOf<Int?>(null)
        private set

    var cargando by mutableStateOf(false)
        private set

    private val _usuarios = MutableStateFlow<List<Usuario>>(emptyList())
    val usuarios: StateFlow<List<Usuario>> = _usuarios.asStateFlow()

    private val _centrosDisponibles = MutableStateFlow<List<String>>(emptyList())
    val centrosDisponibles: StateFlow<List<String>> = _centrosDisponibles.asStateFlow()

    var mensajeGestionUsuarios by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            funcionarioDao.observarTodos().collect { funcionarios ->
                _centrosDisponibles.value = funcionarios
                    .map { it.centroSalud.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.uppercase() }
                    .sorted()
            }
        }
    }

    fun cambiarRut(valor: String) {
        errorRut = false
        val limpio = valor.trim().replace(".", "")
        // Permite pegar un RUT completo con verificador K desde el teclado numérico.
        rut = if (limpio.matches(Regex("[0-9]{7,8}-[kK]"))) {
            limpio.dropLast(2) + "K"
        } else {
            valor.filter { it in '0'..'9' }
        }
        errorLogin = null
    }
    fun cambiarPassword(valor: String) {
        errorPassword = false
        password = valor
        errorLogin = null
    }

    fun login(onExito: () -> Unit) {
        if (cargando) return
        errorRut = rut.isBlank()
        errorPassword = password.isBlank()
        errorLogin = null
        if (errorRut || errorPassword) return

        val sinGuion = rut
        val rutBuscado = if (sinGuion.length >= 2) sinGuion.dropLast(1) + "-" + sinGuion.last() else sinGuion
        val claveIngresada = password

        viewModelScope.launch {
            cargando = true

            try {
                val usuario = authRepository.autenticar(rutBuscado, claveIngresada)
                if (usuario == null) {
                    errorLogin = "La cuenta o el rol no coincide con los datos de este dispositivo."
                    return@launch
                }

                if (!usuario.activo) {
                    errorLogin = "Usuario inactivo"
                    return@launch
                }

                val idFuncionario =
                    if (usuario.rol == RolUsuario.FUNCIONARIO) {
                        funcionarioDao.buscarPorRutNormalizado(
                            normalizarRut(usuario.rut)
                        )?.id
                    } else {
                        null
                    }

                if (usuario.rol == RolUsuario.FUNCIONARIO && idFuncionario == null) {
                    usuarioActual = null
                    funcionarioActualId = null
                    errorLogin =
                        "No existe un expediente asociado a este RUT. Contacta a Recursos Humanos."
                    return@launch
                }

                usuarioActual = usuario
                funcionarioActualId = idFuncionario
                errorLogin = null
                password = ""
                onExito()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: retrofit2.HttpException) {
                errorLogin = when (e.code()) {
                    401, 403 -> "RUT o contraseña incorrectos, o cuenta inactiva."
                    429 -> "Demasiados intentos. Espera un minuto y vuelve a intentar."
                    else -> "El servidor no pudo validar la cuenta. Intenta nuevamente."
                }
            } catch (_: java.io.IOException) {
                errorLogin = "No se pudo conectar al servidor. Revisa la conexión e intenta nuevamente."
            } catch (_: Exception) {
                errorLogin = "No se pudo iniciar sesión. Intenta nuevamente."
            } finally {
                cargando = false
            }
        }
    }

    fun cargarUsuarios() {
        viewModelScope.launch {
            try {
                _usuarios.value = dao.listarTodos().map { it.toModel() }
            } catch (_: Exception) {
                mensajeGestionUsuarios = "No se pudieron cargar las cuentas."
            }
        }
    }

    fun crearUsuario(
        nombre: String,
        rut: String,
        rol: RolUsuario,
        claveInicial: String,
        centroAsignado: String?,
        onResultado: (String?) -> Unit
    ) {
        val nombreLimpio = nombre.trim()
        val rutLimpio = normalizarRut(rut)
        val clave = claveInicial

        val errorValidacion = ValidacionCuenta.validar(
            nombre = nombreLimpio,
            rutNormalizado = rutLimpio,
            claveInicial = clave,
            rol = rol,
            centroAsignado = centroAsignado
        )
        if (errorValidacion != null) {
            onResultado(errorValidacion)
            return
        }

        viewModelScope.launch {
            try {
                if (dao.buscarPorRut(rutLimpio) != null) {
                    onResultado("Ya existe una cuenta con ese RUT.")
                    return@launch
                }

                val sal = PasswordHasher.nuevaSal()
                val hash = withContext(Dispatchers.Default) {
                    PasswordHasher.hash(clave, sal)
                }

                val cuenta = UsuarioEntity(
                        id = 0,
                        nombre = nombreLimpio,
                        rut = rutLimpio,
                        rol = rol.name,
                        activo = true,
                        passwordHash = hash,
                        salt = sal,
                        centroAsignado = centroAsignado
                    )
                dao.insertar(cuenta)
                try {
                    authRepository.sincronizar(cuenta)
                } catch (_: Exception) {
                    mensajeGestionUsuarios = "Cuenta creada localmente, pero no se pudo sincronizar con Spring Boot."
                }

                cargarUsuarios()
                onResultado(null)
            } catch (_: Exception) {
                onResultado("No se pudo crear la cuenta. Revisa que el RUT no esté repetido.")
            }
        }
    }

    fun asignarCentroUsuario(id: Int, centro: String?) {
        viewModelScope.launch {
            try {
                dao.actualizarCentro(id, centro)
                cargarUsuarios()
                mensajeGestionUsuarios = "Centro asignado actualizado."
            } catch (_: Exception) {
                mensajeGestionUsuarios = "No se pudo actualizar el centro asignado."
            }
        }
    }

    fun cambiarEstadoUsuario(id: Int, activo: Boolean) {
        if (id == usuarioActual?.id && !activo) {
            mensajeGestionUsuarios =
                "No puedes desactivar tu propia cuenta mientras tienes sesión iniciada."
            return
        }

        viewModelScope.launch {
            try {
                val filasActualizadas = dao.actualizarEstado(id, activo)

                if (filasActualizadas > 0) {
                    cargarUsuarios()
                    mensajeGestionUsuarios =
                        if (activo) "Cuenta activada." else "Cuenta desactivada."
                } else {
                    mensajeGestionUsuarios = "No se encontró la cuenta."
                }
            } catch (_: Exception) {
                mensajeGestionUsuarios = "No se pudo actualizar el estado de la cuenta."
            }
        }
    }

    fun limpiarMensajeGestionUsuarios() {
        mensajeGestionUsuarios = null
    }

    fun logout() {
        usuarioActual = null
        funcionarioActualId = null
        errorRut = false
        errorPassword = false
        rut = ""
        password = ""
        errorLogin = null
    }

    private fun normalizarRut(valor: String): String =
        valor.replace(".", "").trim().uppercase()

}
