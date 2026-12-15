package com.example.gestionclinica.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.data.toEntity
import com.example.gestionclinica.data.toModel
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.EspecificacionDocumento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.security.AccesoporRol
import com.example.gestionclinica.security.ValidacionFuncionario
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DocumentoViewModel(application: Application, database: AppDatabase) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, AppDatabase.getInstance(application))

    private val dao = database.documentoDao()
    private val cambios = com.example.gestionclinica.repository.SolicitudCambioRepository(database)
    var errorGuardado by mutableStateOf<String?>(null)
        private set
    var guardandoEdicion by mutableStateOf(false)
        private set

    fun prepararPropuestaEdicion(directa: Boolean): Pair<Documento, List<String>>? {
        errorGuardado = null
        val original = documentoEnEdicion ?: return null
        if (estado.isBlank()) { errorEstado = "Requerido"; return null }
        if (directa && estado != "Vigente") {
            errorEstado = "Confirma el estado Vigente para guardar la actualización."
            return null
        }
        if (!directa && motivoCambio.isBlank()) {
            errorMotivoCambio = "Indica el motivo de la solicitud."
            return null
        }
        val propuesta = crearPropuesta(original)
        val campos = buildList {
            if (original.estado != propuesta.estado) add("Estado")
            if (original.clasificacion != propuesta.clasificacion) add("Datos del documento")
            if (original.paginasEscaneadas != propuesta.paginasEscaneadas ||
                original.pdfEscaneado != propuesta.pdfEscaneado) add("Archivos adjuntos")
        }
        if (campos.isEmpty()) {
            errorGuardado = "No hay cambios para guardar."
            return null
        }
        return propuesta to campos
    }

    fun guardarEdicionDirecta(propuesta: Documento, campos: List<String>, completar: (Boolean) -> Unit) {
        if (guardandoEdicion) return
        val usuario = usuarioAutorizado
        if (usuario == null || !usuario.activo || usuario.rol != RolUsuario.RECURSOS_HUMANOS ||
            documentoEnEdicion?.id != propuesta.id ||
            !AccesoporRol.puedeVerDocumento(usuario, propuesta, funcionariosPorId[propuesta.funcionarioId])) {
            errorGuardado = "No tienes permiso para actualizar este documento."
            completar(false)
            return
        }
        guardandoEdicion = true
        viewModelScope.launch {
            try {
                val guardado = cambios.actualizarDirectamentePorRecursosHumanos(
                    propuesta.id, usuario.id, propuesta, campos
                )
                if (guardado) {
                    documentoSeleccionado = propuesta
                    documentoEnEdicion = null
                } else errorGuardado = "El documento ya no existe."
                completar(guardado)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                errorGuardado = e.message ?: "No se pudo guardar el cambio. Inténtalo de nuevo."
                completar(false)
            } finally {
                guardandoEdicion = false
            }
        }
    }

    // Último id usado; evita repetir ids si se guardan dos documentos seguidos
    // antes de que la BD notifique el cambio.
    private var ultimoId = 0

    // CAMPOS GENERALES
    var tipo by mutableStateOf("")
        private set
    var funcionarioId by mutableStateOf<Int?>(null)
        private set
    var estado by mutableStateOf("")
        private set
    var motivoCambio by mutableStateOf("")
        private set
    var errorMotivoCambio by mutableStateOf<String?>(null)
        private set
    var solicitudAnteriorId by mutableStateOf<Int?>(null)
        private set

    // CAMPOS ESPECÍFICOS: Laboral
    var subtipoLaboral by mutableStateOf("")
        private set

    // CAMPOS ESPECÍFICOS: Permiso
    var tipoSolicitud by mutableStateOf("")
        private set
    var respaldo by mutableStateOf("")
        private set
    var fechaInicio by mutableStateOf("")
        private set
    var fechaFin by mutableStateOf("")
        private set
    var estadoAprobacion by mutableStateOf("")
        private set

    // CAMPOS ESPECÍFICOS: Capacitacion
    var nombreCurso by mutableStateOf("")
        private set
    var certificadoRespaldo by mutableStateOf("")
        private set
    var cantidadHoras by mutableStateOf("")
        private set
    var estadoValidacion by mutableStateOf("")
        private set

    // DOCUMENTO ESCANEADO (rutas de archivo como texto)
    val paginasEscaneadas = mutableStateListOf<String>()

    var pdfEscaneado by mutableStateOf<String?>(null)
        private set

    // ERRORES Y MENSAJES
    var errorTipo by mutableStateOf<String?>(null)
        private set
    var errorFuncionario by mutableStateOf<String?>(null)
        private set
    var errorEstado by mutableStateOf<String?>(null)
        private set
    var mensajeExito by mutableStateOf<String?>(null)
        private set

    // Espejo en memoria de la tabla "documentos"; se actualiza solo cuando cambia la BD.
    val documentos = mutableStateListOf<Documento>()
    var documentoSeleccionado by mutableStateOf<Documento?>(null)
        private set
    var documentoEnEdicion by mutableStateOf<Documento?>(null)
        private set
    var funcionarioPermitidoId by mutableStateOf<Int?>(null)
        private set
    private var usuarioAutorizado: Usuario? = null
    private var funcionariosPorId: Map<Int, Funcionario> = emptyMap()

    fun restringirAFuncionario(id: Int?) {
        funcionarioPermitidoId = id
    }

    fun establecerAutorizacion(usuario: Usuario?, funcionarios: List<Funcionario>) {
        usuarioAutorizado = usuario
        funcionariosPorId = funcionarios.associateBy { it.id }
        val seleccionado = documentoSeleccionado
        if (seleccionado != null && !AccesoporRol.puedeVerDocumento(
                usuario,
                seleccionado,
                funcionariosPorId[seleccionado.funcionarioId]
            )
        ) {
            documentoSeleccionado = null
        }
    }

    init {
        viewModelScope.launch {
            ultimoId = maxOf(ultimoId, dao.maxId() ?: 0)
        }
        viewModelScope.launch {
            dao.observarTodos().collect { lista ->
                documentos.clear()
                documentos.addAll(lista.map { it.toModel() })
                documentoSeleccionado?.let { anterior ->
                    documentoSeleccionado = documentos.firstOrNull { it.id == anterior.id }
                }
            }
        }
    }

    // MÉTODOS DE CAMBIO GENERALES
    fun cambiarTipo(valor: String) { tipo = valor; errorTipo = null }
    fun cambiarFuncionario(id: Int?) { funcionarioId = id; errorFuncionario = null }
    fun cambiarEstado(valor: String) { estado = valor; errorEstado = null }
    fun cambiarMotivoCambio(valor: String) { motivoCambio = valor; errorMotivoCambio = null }

    // MÉTODOS DE CAMBIO ESPECÍFICOS
    fun cambiarSubtipoLaboral(valor: String) { subtipoLaboral = valor }
    fun cambiarTipoSolicitud(valor: String) { tipoSolicitud = valor }
    fun cambiarRespaldo(valor: String) { respaldo = valor }
    fun cambiarFechaInicio(valor: String) { fechaInicio = valor }
    fun cambiarFechaFin(valor: String) { fechaFin = valor }
    fun cambiarEstadoAprobacion(valor: String) { estadoAprobacion = valor }
    fun cambiarNombreCurso(valor: String) { nombreCurso = valor }
    fun cambiarCertificadoRespaldo(valor: String) { certificadoRespaldo = valor }
    fun cambiarCantidadHoras(valor: String) { cantidadHoras = valor }
    fun cambiarEstadoValidacion(valor: String) { estadoValidacion = valor }

    fun establecerEscaneo(paginas: List<String>, pdf: String?) {
        paginasEscaneadas.clear()
        paginasEscaneadas.addAll(paginas)
        pdfEscaneado = pdf
    }

    fun quitarEscaneo() {
        paginasEscaneadas.clear()
        pdfEscaneado = null
    }

    fun seleccionarDocumento(documento: Documento) {
        if (!AccesoporRol.puedeVerDocumento(
                usuarioAutorizado,
                documento,
                funcionariosPorId[documento.funcionarioId]
            )
        ) return

        documentoSeleccionado = documento
    }

    fun obtenerDocumentosPorFuncionario(idFuncionario: Int): List<Documento> =
        documentos.filter {
            it.funcionarioId == idFuncionario && AccesoporRol.puedeVerDocumento(
                usuarioAutorizado,
                it,
                funcionariosPorId[it.funcionarioId]
            )
        }

    fun documentosVisibles(funcionarioIdPermitido: Int?): List<Documento> =
        documentos.filter { documento ->
            (funcionarioIdPermitido == null || documento.funcionarioId == funcionarioIdPermitido) &&
                AccesoporRol.puedeVerDocumento(
                    usuarioAutorizado,
                    documento,
                    funcionariosPorId[documento.funcionarioId]
                )
        }

    fun prepararRegistroParaFuncionario(idFuncionario: Int) {
        limpiarFormulario()
        funcionarioId = idFuncionario
    }

    fun limpiarFormulario() {
        errorGuardado = null
        tipo = ""; funcionarioId = null; estado = ""
        motivoCambio = ""; errorMotivoCambio = null; solicitudAnteriorId = null
        subtipoLaboral = ""
        tipoSolicitud = ""; respaldo = ""; fechaInicio = ""; fechaFin = ""; estadoAprobacion = ""
        nombreCurso = ""; certificadoRespaldo = ""; cantidadHoras = ""; estadoValidacion = ""
        errorTipo = null; errorFuncionario = null; errorEstado = null; mensajeExito = null
        quitarEscaneo()
        documentoEnEdicion = null
    }

    fun guardarDocumento(usuarioLogueadoId: Int = 1): Boolean {
        // Una edición nunca debe entrar por la creación de documentos.
        if (documentoEnEdicion != null) {
            errorGuardado = "Guarda la edición mediante el flujo de cambios."
            return false
        }
        val fid = funcionarioId
        if (tipo.isBlank()) { errorTipo = "Requerido"; return false }
        if (fid == null) { errorFuncionario = "Requerido"; return false }
        if (funcionariosPorId.isNotEmpty() && !funcionariosPorId.containsKey(fid)) {
            errorFuncionario = "El funcionario seleccionado no existe"
            return false
        }
        if (estado.isBlank()) { errorEstado = "Requerido"; return false }

        if (tipo == "Permiso") {
            if (fechaInicio.isNotBlank() && !ValidacionFuncionario.fechaIngresoValida(fechaInicio)) {
                errorGuardado = "La fecha de inicio debe tener formato YYYY-MM-DD"
                return false
            }
            if (fechaFin.isNotBlank() && !ValidacionFuncionario.fechaIngresoValida(fechaFin)) {
                errorGuardado = "La fecha de término debe tener formato YYYY-MM-DD"
                return false
            }
            if (fechaInicio.isNotBlank() && fechaFin.isNotBlank() && fechaFin < fechaInicio) {
                errorGuardado = "La fecha de término no puede ser anterior a la fecha de inicio"
                return false
            }
        }

        if (tipo == "Capacitacion" && (cantidadHoras.toIntOrNull() ?: 0) <= 0) {
            errorGuardado = "Las horas de capacitación deben ser mayores que cero"
            return false
        }

        val especificacion = when (tipo) {
            "Laboral" -> EspecificacionDocumento.Laboral(subtipo = subtipoLaboral)
            "Permiso" -> EspecificacionDocumento.Permiso(
                tipoSolicitud = tipoSolicitud,
                respaldo = respaldo,
                fechaInicio = fechaInicio,
                fechaFin = fechaFin,
                estadoAprobacion = estadoAprobacion
            )
            "Capacitacion" -> EspecificacionDocumento.Capacitacion(
                nombreCurso = nombreCurso,
                certificadoRespaldo = certificadoRespaldo,
                cantidadHoras = cantidadHoras.toIntOrNull() ?: 0,
                estadoValidacion = estadoValidacion
            )
            else -> EspecificacionDocumento.General
        }

        val nuevoId = maxOf(ultimoId, documentos.maxOfOrNull { it.id } ?: 0) + 1
        ultimoId = nuevoId

        val nuevoDocumento = Documento(
            id = nuevoId,
            funcionarioId = funcionarioId!!,
            usuarioCargaId = usuarioLogueadoId,
            fechaCarga = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()),
            estado = estado,
            clasificacion = especificacion,
            paginasEscaneadas = paginasEscaneadas.toList(),
            pdfEscaneado = pdfEscaneado
        )

        // ROOM: la lista de los documentos se guardan aca
        viewModelScope.launch { dao.insertar(nuevoDocumento.toEntity()) }
        documentoSeleccionado = nuevoDocumento
        return true
    }

    fun prepararEdicion(
        documento: Documento,
        valoresIniciales: Documento = documento,
        solicitudAnteriorId: Int? = null
    ) {
        limpiarFormulario()
        documentoEnEdicion = documento
        this.solicitudAnteriorId = solicitudAnteriorId
        funcionarioId = valoresIniciales.funcionarioId
        estado = valoresIniciales.estado

        when (val c = valoresIniciales.clasificacion) {
            is EspecificacionDocumento.Laboral -> {
                tipo = "Laboral"
                subtipoLaboral = c.subtipo
            }
            is EspecificacionDocumento.Permiso -> {
                tipo = "Permiso"
                tipoSolicitud = c.tipoSolicitud
                respaldo = c.respaldo
                fechaInicio = c.fechaInicio
                fechaFin = c.fechaFin
                estadoAprobacion = c.estadoAprobacion
            }
            is EspecificacionDocumento.Capacitacion -> {
                tipo = "Capacitacion"
                nombreCurso = c.nombreCurso
                certificadoRespaldo = c.certificadoRespaldo
                cantidadHoras = c.cantidadHoras.toString()
                estadoValidacion = c.estadoValidacion
            }
            is EspecificacionDocumento.General -> tipo = "General"
        }
        establecerEscaneo(valoresIniciales.paginasEscaneadas, valoresIniciales.pdfEscaneado)
    }

    private fun crearPropuesta(original: Documento): Documento {
        val especificacion = when (tipo) {
            "Laboral" -> EspecificacionDocumento.Laboral(subtipoLaboral)
            "Permiso" -> EspecificacionDocumento.Permiso(
                tipoSolicitud, respaldo, fechaInicio, fechaFin, estadoAprobacion
            )
            "Capacitacion" -> EspecificacionDocumento.Capacitacion(
                nombreCurso, certificadoRespaldo,
                cantidadHoras.toIntOrNull() ?: 0, estadoValidacion
            )
            else -> EspecificacionDocumento.General
        }
        return original.copy(
            estado = estado,
            clasificacion = especificacion,
            paginasEscaneadas = paginasEscaneadas.toList(),
            pdfEscaneado = pdfEscaneado
        )
    }
}
