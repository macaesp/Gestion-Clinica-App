package com.example.gestionclinica.navigation

import androidx.compose.material.icons.filled.Person
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import com.example.gestionclinica.ui.components.ScreenHeader
import com.example.gestionclinica.model.EspecificacionDocumento
import com.example.gestionclinica.model.Documento
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.gestionclinica.ui.components.esFuncionario
import com.example.gestionclinica.ui.components.puedeGestionarFuncionarios
import com.example.gestionclinica.ui.components.puedeRegistrarDocumentos
import com.example.gestionclinica.ui.components.puedeVerAuditoria
import com.example.gestionclinica.ui.components.puedeGestionarCuentas
import com.example.gestionclinica.ui.screens.*
import com.example.gestionclinica.viewmodel.AuthViewModel
import com.example.gestionclinica.viewmodel.DocumentoViewModel
import com.example.gestionclinica.viewmodel.FuncionarioViewModel
import com.example.gestionclinica.viewmodel.TrazabilidadViewModel
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.security.AccesoporRol
import com.example.gestionclinica.security.SolicitudesCambios
import com.example.gestionclinica.viewmodel.SolicitudCambioViewModel

private data class DestinoInferior(
    val ruta: String,
    val etiqueta: String,
    val icono: ImageVector
)

@Composable
fun AppNavigation(viewModel: DocumentoViewModel) {
    val navController = rememberNavController()
    val funcionarioViewModel: FuncionarioViewModel = viewModel()
    val authViewModel: AuthViewModel = viewModel()
    val trazabilidadViewModel: TrazabilidadViewModel = viewModel()
    val solicitudesViewModel: SolicitudCambioViewModel = viewModel()

    val rol = authViewModel.usuarioActual?.rol
    val esFuncionario = rol.esFuncionario()
    val funcionarioIdPermitido =
        if (esFuncionario) authViewModel.funcionarioActualId else null
    val usuarioAutenticado = authViewModel.usuarioActual
    val todosLosFuncionarios = funcionarioViewModel.todosLosFuncionarios

    LaunchedEffect(usuarioAutenticado, todosLosFuncionarios, esFuncionario, funcionarioIdPermitido) {
        funcionarioViewModel.establecerUsuarioAutorizado(usuarioAutenticado)
        viewModel.establecerAutorizacion(usuarioAutenticado, todosLosFuncionarios)
        viewModel.restringirAFuncionario(funcionarioIdPermitido)
    }

    val puedeVerDocumento: (com.example.gestionclinica.model.Documento) -> Boolean = { documento ->
        AccesoporRol.puedeVerDocumento(
            usuarioAutenticado,
            documento,
            todosLosFuncionarios.firstOrNull { it.id == documento.funcionarioId }
        )
    }

    fun documentosDelResumen(pendientes: Boolean): List<Documento> {
        val visibles = viewModel.documentos.filter(puedeVerDocumento)
        if (pendientes) return visibles.filter { it.estado == "Pendiente" }
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val calendario = Calendar.getInstance()
        val hoy = formato.format(calendario.time)
        calendario.add(Calendar.DAY_OF_YEAR, 30)
        val limite = formato.format(calendario.time)
        return visibles.filter { doc ->
            val fin = (doc.clasificacion as? EspecificacionDocumento.Permiso)?.fechaFin
            doc.estado == "Vigente" && fin != null && fin in hoy..limite &&
                runCatching { formato.format(formato.parse(fin)!!) == fin }.getOrDefault(false)
        }
    }

    val destinos = buildList {
        add(DestinoInferior("home", "Inicio", Icons.Default.Home))
        add(DestinoInferior("mensajes", "Mensajes", Icons.AutoMirrored.Filled.Chat))

        if (!esFuncionario && rol != RolUsuario.ADMINISTRADOR_SISTEMA) {
            add(DestinoInferior("funcionarios", "Funcionarios", Icons.Default.People))
        }

        if (rol != RolUsuario.ADMINISTRADOR_SISTEMA) {
            add(DestinoInferior("documentos", "Documentos", Icons.Default.Folder))
        }

        if (esFuncionario) add(DestinoInferior("perfil", "Perfil", Icons.Default.Person))
        if (rol.puedeVerAuditoria()) {
            add(DestinoInferior("trazabilidad", "Auditoría", Icons.Default.Security))
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val rutaActual = backStackEntry?.destination?.route
    val mostrarBarraInferior =
        rutaActual != null && destinos.any { it.ruta == rutaActual }

    fun irADestinoPrincipal(ruta: String) {
        navController.navigate(ruta) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun irARegistro() {
        viewModel.limpiarFormulario()
        navController.navigate("registro")
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (mostrarBarraInferior) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    destinos.forEach { destino ->
                        NavigationBarItem(
                            selected = rutaActual == destino.ruta,
                            onClick = { irADestinoPrincipal(destino.ruta) },
                            icon = {
                                Icon(destino.icono, contentDescription = null)
                            },
                            label = {
                                Text(destino.etiqueta, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor =
                                    MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "login",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("login") {
                LoginScreen(
                    authViewModel = authViewModel,
                    onLoginSuccess = {
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable("home") {
                HomeScreen(
                    authViewModel = authViewModel,
                    onVerFuncionarios = {
                        irADestinoPrincipal("funcionarios")
                    },
                    onRegistrarDocumento = {
                        if (esFuncionario && funcionarioIdPermitido != null) {
                            viewModel.prepararRegistroParaFuncionario(funcionarioIdPermitido)
                            navController.navigate("registro")
                        } else {
                            irARegistro()
                        }
                    },
                    onVerDocumentos = {
                        irADestinoPrincipal("documentos")
                    },
                    onVerTrazabilidad = {
                        irADestinoPrincipal("trazabilidad")
                    },
                    onAdministrarCuentas = {
                        if (rol.puedeGestionarCuentas()) {
                            navController.navigate("gestionUsuarios")
                        }
                    },
                    onLogout = {
                        navController.navigate("login") {
                            popUpTo("home") { inclusive = true }
                        }
                    },
                    onVerPerfil = { navController.navigate("perfil") },
                    onVerSolicitudes = { navController.navigate("solicitudesCambio") },
                    totalDocumentos = viewModel.documentos.count(puedeVerDocumento),
                    porVencer = documentosDelResumen(false).size,
                    documentosPendientes = documentosDelResumen(true).size,
                    onPendientes = { navController.navigate("pendientes") },
                    onVencimientos = { navController.navigate("vencimientos") },
                    onAvisos = { navController.navigate("avisos") },
                    esFuncionario = esFuncionario
                )
            }

            composable("avisos") {
                Column {
                    ScreenHeader("Avisos", onBack = { navController.popBackStack() })
                    TextButton({ navController.navigate("pendientes") }, Modifier.fillMaxWidth()) {
                        Text("Documentos pendientes · ${documentosDelResumen(true).size}")
                    }
                    TextButton({ navController.navigate("vencimientos") }, Modifier.fillMaxWidth()) {
                        Text("Permisos que vencen en 30 días · ${documentosDelResumen(false).size}")
                    }
                }
            }
            listOf("pendientes", "vencimientos").forEach { ruta ->
                composable(ruta) {
                    ListaDocumentosScreen(
                        viewModel = viewModel,
                        titulo = if (ruta == "pendientes") "Pendientes" else "Permisos por vencer",
                        documentosPermitidos = documentosDelResumen(ruta == "pendientes"),
                        onVolver = { navController.popBackStack() },
                        onDocumentoClick = { doc ->
                            if (puedeVerDocumento(doc)) {
                                viewModel.seleccionarDocumento(doc)
                                navController.navigate("detalle")
                            }
                        }
                    )
                }
            }
            composable("mensajes") {
                usuarioAutenticado?.let { ChatPanel(usuario = it) }
            }

            composable("gestionUsuarios") {
                if (rol.puedeGestionarCuentas()) {
                    GestionUsuariosScreen(
                        authViewModel = authViewModel,
                        onVolver = { navController.popBackStack() }
                    )
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                }
            }

            composable("perfil") {
                if (esFuncionario) {
                    val funcionarioActual = todosLosFuncionarios.firstOrNull {
                        it.id == funcionarioIdPermitido
                    }
                    if (funcionarioActual != null) {
                        funcionarioViewModel.seleccionarFuncionario(funcionarioActual)
                        ExpedienteScreen(
                            viewModel = funcionarioViewModel,
                            onVerDocumentos = { navController.navigate("documentos") },
                            onRegistrarDocumento = {
                                viewModel.prepararRegistroParaFuncionario(funcionarioActual.id)
                                navController.navigate("registro")
                            },
                            onVolver = { navController.popBackStack() }
                        )
                    } else {
                        navController.navigate("home") {
                            popUpTo("home") { inclusive = false }
                        }
                    }
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                }
            }

            composable("solicitudesCambio") {
                usuarioAutenticado?.let { usuario ->
                    SolicitudesCambioScreen(
                        usuario = usuario,
                        viewModel = solicitudesViewModel,
                        documentos = viewModel.documentosVisibles(funcionarioIdPermitido),
                        funcionarios = todosLosFuncionarios,
                        onVolver = { navController.popBackStack() },
                        onCorregir = { solicitud ->
                            val original = viewModel.documentos.firstOrNull { it.id == solicitud.documentoId }
                            if (original != null && solicitud.solicitanteId == usuario.id &&
                                solicitudesViewModel.esRechazada(solicitud) &&
                                solicitudesViewModel.puedeVerSolicitud(usuario, solicitud, viewModel.documentos, todosLosFuncionarios)) {
                                solicitudesViewModel.limpiarMensaje()
                                viewModel.prepararEdicion(original, solicitudesViewModel.propuestaComoDocumento(solicitud), solicitud.id)
                                navController.navigate("registro")
                            }
                        }
                    )
                }
            }

            composable("funcionarios") {
                if (esFuncionario || rol == RolUsuario.ADMINISTRADOR_SISTEMA) {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                } else {
                    FuncionariosScreen(
                        usuario = usuarioAutenticado,
                        viewModel = funcionarioViewModel,
                        onFuncionarioClick = { funcionario ->
                            funcionarioViewModel.seleccionarFuncionario(funcionario)
                            navController.navigate("expediente")
                        },
                        onAgregar = if (rol.puedeGestionarFuncionarios()) {
                            {
                                funcionarioViewModel.limpiarFormularioNuevo()
                                navController.navigate("nuevoFuncionario")
                            }
                        } else {
                            null
                        }
                    )
                }
            }

            composable("nuevoFuncionario") {
                if (rol.puedeGestionarFuncionarios()) {
                    RegistroFuncionarioScreen(
                        viewModel = funcionarioViewModel,
                        onGuardado = { navController.popBackStack() },
                        onVolver = { navController.popBackStack() }
                    )
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                }
            }

            composable("expediente") {
                val funcionarioActual = funcionarioViewModel.funcionarioSeleccionado
                if (
                    funcionarioActual != null &&
                    AccesoporRol.puedeVerExpediente(usuarioAutenticado, funcionarioActual)
                ) {
                    ExpedienteScreen(
                        viewModel = funcionarioViewModel,
                        onVerDocumentos = {
                            navController.navigate("documentosFuncionario")
                        },
                        onRegistrarDocumento = {
                            val id = funcionarioViewModel.funcionarioSeleccionado?.id
                            if (id != null) {
                                viewModel.prepararRegistroParaFuncionario(id)
                            }
                            navController.navigate("registro")
                        },
                        onVolver = { navController.popBackStack() }
                    )
                }
            }

            composable("documentosFuncionario") {
                if (!esFuncionario && rol != RolUsuario.ADMINISTRADOR_SISTEMA) {
                    ListaDocumentosScreen(
                        viewModel = viewModel,
                        funcionarioFiltroId =
                            funcionarioViewModel.funcionarioSeleccionado?.id,
                        documentosPermitidos = funcionarioViewModel.funcionarioSeleccionado
                            ?.let { viewModel.obtenerDocumentosPorFuncionario(it.id) }
                            .orEmpty(),
                        onDocumentoClick = { documento ->
                            if (puedeVerDocumento(documento)) {
                                viewModel.seleccionarDocumento(documento)
                                navController.navigate("detalle")
                            }
                        },
                        onVolver = { navController.popBackStack() }
                    )
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                }
            }

            composable("registro") {
                val documentoEnEdicion = viewModel.documentoEnEdicion
                if (rol.puedeRegistrarDocumentos() || documentoEnEdicion != null) {
                    RegistroDocumentoScreen(
                        viewModel = viewModel,
                        usuarioId = authViewModel.usuarioActual?.id ?: 0,
                        esFuncionario = esFuncionario,
                        edicionDirectaRecursosHumanos =
                            documentoEnEdicion != null && rol == RolUsuario.RECURSOS_HUMANOS,
                        funcionarioId = funcionarioIdPermitido,
                        mensajeSolicitud = solicitudesViewModel.mensaje,
                        enviandoSolicitud = solicitudesViewModel.procesando,
                        onSolicitudCambio = { propuesta, campos ->
                            val usuario = usuarioAutenticado
                            if (usuario != null && documentoEnEdicion != null) {
                                solicitudesViewModel.enviar(
                                    usuario, documentoEnEdicion, propuesta, viewModel.motivoCambio,
                                    campos, todosLosFuncionarios, viewModel.solicitudAnteriorId
                                ) {
                                    viewModel.limpiarFormulario()
                                    navController.navigate("solicitudesCambio") {
                                        popUpTo("registro") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },
                        onEdicionDirectaGuardada = viewModel::guardarEdicionDirecta,
                        onDocumentoGuardado = {
                            val idUsuario = authViewModel.usuarioActual?.id ?: 0
                            val docNuevo = viewModel.documentoSeleccionado

                            if (docNuevo != null && documentoEnEdicion == null) {
                                trazabilidadViewModel.registrarAccion(
                                    documentoId = docNuevo.id,
                                    usuarioId = idUsuario,
                                    accion = "CREACIÓN",
                                    detalles =
                                        "Documento creado tipo: ${docNuevo.clasificacion::class.simpleName}"
                                )
                            }

                            navController.navigate("detalle") {
                                popUpTo("registro") { inclusive = true }
                            }
                        },
                        onVolver = { navController.popBackStack() }
                    )
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                }
            }

            composable("detalle") {
                val docActual = viewModel.documentoSeleccionado
                val idUsuario = authViewModel.usuarioActual?.id ?: 0

                LaunchedEffect(docActual?.id) {
                    if (docActual != null) {
                        trazabilidadViewModel.registrarAccion(
                            documentoId = docActual.id,
                            usuarioId = idUsuario,
                            accion = "CONSULTA",
                            detalles = "Documento visualizado"
                        )
                    }
                }

                val documentoPermitido = docActual != null && puedeVerDocumento(docActual)

                if (documentoPermitido) {
                    DetalleDocumentoScreen(
                        viewModel = viewModel,
                        historial = trazabilidadViewModel.historial
                            .filter { it.documentoId == docActual.id }
                            .reversed(),
                        nombreUsuario = trazabilidadViewModel::nombreUsuario,
                        mostrarHistorial = true,
                        puedeSolicitarCambio = SolicitudesCambios.puedeSolicitar(
                            usuarioAutenticado, docActual, docActual,
                            todosLosFuncionarios.firstOrNull { it.id == docActual.funcionarioId }
                        ),
                        etiquetaAccionEdicion =
                            if (rol == RolUsuario.RECURSOS_HUMANOS) "Modificar documento"
                            else "Solicitar modificación",
                        onEditar = {
                            solicitudesViewModel.limpiarMensaje()
                            viewModel.prepararEdicion(docActual)
                            navController.navigate("registro")
                        },
                        onVolver = { navController.popBackStack() }
                    )
                } else {
                    navController.navigate("documentos") {
                        popUpTo("home")
                    }
                }
            }

            composable("documentos") {
                if (rol == RolUsuario.ADMINISTRADOR_SISTEMA) {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                } else ListaDocumentosScreen(
                    viewModel = viewModel,
                    onDocumentoClick = { documento ->
                        if (puedeVerDocumento(documento)) {
                            viewModel.seleccionarDocumento(documento)
                            navController.navigate("detalle")
                        }
                    },
                    documentosPermitidos = viewModel.documentosVisibles(funcionarioIdPermitido),
                    soloFuncionarioId = funcionarioIdPermitido,
                    onRegistrar = if (rol.puedeRegistrarDocumentos()) {
                        {
                            if (esFuncionario && funcionarioIdPermitido != null) {
                                viewModel.prepararRegistroParaFuncionario(funcionarioIdPermitido)
                                navController.navigate("registro")
                            } else {
                                irARegistro()
                            }
                        }
                    } else {
                        null
                    }
                )
            }

            composable("trazabilidad") {
                if (rol.puedeVerAuditoria()) {
                    TrazabilidadScreen(
                        trazabilidadViewModel = trazabilidadViewModel
                    )
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = false }
                    }
                }
            }
        }
    }
}
