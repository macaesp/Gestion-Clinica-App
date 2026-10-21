package com.example.gestionclinica.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.DocumentoDao
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.EspecificacionDocumento
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DocumentoViewModel(private val documentoDao: DocumentoDao) : ViewModel() {
    val documentos = mutableStateListOf<Documento>()
    var documentoSeleccionado by mutableStateOf<Documento?>(null)
        private set

    var funcionarioId by mutableStateOf<Int?>(null)
    var tipo by mutableStateOf("Laboral")
    var estado by mutableStateOf("Vigente")
    var errorFuncionario by mutableStateOf<String?>(null)

    // Variables de estado para los campos dinámicos del formulario
    var subtipoLaboral by mutableStateOf("")
        private set
    var tipoSolicitud by mutableStateOf("")
        private set
    var fechaInicio by mutableStateOf("")
        private set
    var fechaFin by mutableStateOf("")
        private set
    var estadoAprobacion by mutableStateOf("")
        private set
    var respaldo by mutableStateOf("")
        private set
    var nombreCurso by mutableStateOf("")
        private set
    var cantidadHoras by mutableStateOf("")
        private set
    var certificadoRespaldo by mutableStateOf("")
        private set
    var estadoValidacion by mutableStateOf("") // <- Campo agregado
        private set

    // Funciones para actualizar el estado desde la UI
    fun cambiarSubtipoLaboral(valor: String) { subtipoLaboral = valor }
    fun cambiarTipoSolicitud(valor: String) { tipoSolicitud = valor }
    fun cambiarFechaInicio(valor: String) { fechaInicio = valor }
    fun cambiarFechaFin(valor: String) { fechaFin = valor }
    fun cambiarEstadoAprobacion(valor: String) { estadoAprobacion = valor }
    fun cambiarRespaldo(valor: String) { respaldo = valor }
    fun cambiarNombreCurso(valor: String) { nombreCurso = valor }
    fun cambiarCantidadHoras(valor: String) { cantidadHoras = valor }
    fun cambiarCertificadoRespaldo(valor: String) { certificadoRespaldo = valor }
    fun cambiarEstadoValidacion(valor: String) { estadoValidacion = valor } // <- Función agregada

    fun cargarDocumentosFuncionario(id: Int) {
        viewModelScope.launch {
            documentos.clear()
            documentos.addAll(documentoDao.obtenerPorFuncionario(id))
        }
    }

    fun seleccionarDocumento(documento: Documento) { documentoSeleccionado = documento }

    fun prepararRegistroParaFuncionario(id: Int) {
        funcionarioId = id
        tipo = "Laboral"
        estado = "Vigente"
        errorFuncionario = null
        // Limpiar campos
        subtipoLaboral = ""; tipoSolicitud = ""; fechaInicio = ""; fechaFin = ""
        estadoAprobacion = ""; respaldo = ""; nombreCurso = ""; cantidadHoras = ""; certificadoRespaldo = ""
        estadoValidacion = ""
    }

    fun cambiarFuncionario(id: Int?) { funcionarioId = id; errorFuncionario = null }
    fun cambiarTipo(nuevoTipo: String) { tipo = nuevoTipo }
    fun cambiarEstado(nuevoEstado: String) { estado = nuevoEstado }

    fun guardarDocumento(onGuardado: () -> Unit) {
        if (funcionarioId == null) { errorFuncionario = "El ID no puede estar vacío"; return }

        val especificacion = when (tipo) {
            "Laboral" -> EspecificacionDocumento.Laboral(subtipoLaboral)
            "Permiso" -> EspecificacionDocumento.Permiso(tipoSolicitud, respaldo, fechaInicio, fechaFin, estadoAprobacion)
            "Capacitacion" -> EspecificacionDocumento.Capacitacion(nombreCurso, certificadoRespaldo, cantidadHoras.toIntOrNull() ?: 0, estadoValidacion)
            else -> EspecificacionDocumento.General
        }

        val fechaActual = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val nuevoDoc = Documento(funcionarioId = funcionarioId!!, usuarioCargaId = 1, fechaCarga = fechaActual, estado = estado, clasificacion = especificacion)

        viewModelScope.launch {
            val idGenerado = documentoDao.insertarDocumento(nuevoDoc)
            documentoSeleccionado = nuevoDoc.copy(id = idGenerado.toInt())
            onGuardado()
        }
    }
}