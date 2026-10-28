package com.example.gestionclinica.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.ui.screens.*
import com.example.gestionclinica.viewmodel.AuthViewModel
import com.example.gestionclinica.viewmodel.DocumentoViewModel
import com.example.gestionclinica.viewmodel.FuncionarioViewModel
import com.example.gestionclinica.viewmodel.TrazabilidadViewModel
import com.example.gestionclinica.ui.screens.RegistroDocumentoScreen

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavigation(database: AppDatabase) {
    val navController = rememberNavController()

    // 1. Creamos el Factory para inyectar los DAOs en los ViewModels
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return when {
                modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(database.usuarioDao()) as T
                modelClass.isAssignableFrom(FuncionarioViewModel::class.java) -> FuncionarioViewModel(database.funcionarioDao()) as T
                modelClass.isAssignableFrom(DocumentoViewModel::class.java) -> DocumentoViewModel(database.documentoDao()) as T
                modelClass.isAssignableFrom(TrazabilidadViewModel::class.java) -> TrazabilidadViewModel(database.trazabilidadDao()) as T
                else -> throw IllegalArgumentException("Clase ViewModel desconocida")
            }
        }
    }

    // 2. Instanciamos los ViewModels usando el Factory
    val authViewModel: AuthViewModel = viewModel(factory = factory)
    val funcionarioViewModel: FuncionarioViewModel = viewModel(factory = factory)
    val viewModel: DocumentoViewModel = viewModel(factory = factory)
    val trazabilidadViewModel: TrazabilidadViewModel = viewModel(factory = factory)

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                authViewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate("home") { popUpTo("login") { inclusive = true } }
                }
            )
        }
        composable("home") {
            HomeScreen(
                authViewModel = authViewModel,
                onVerFuncionarios = { navController.navigate("funcionarios") },
                onRegistrarDocumento = { navController.navigate("registro") },
                onVerDocumentos = { navController.navigate("documentos") },
                onVerTrazabilidad = { navController.navigate("trazabilidad") },
                onLogout = { navController.navigate("login") { popUpTo(0) } }
            )
        }
        composable(route = "funcionarios") {
            FuncionariosScreen(
                viewModel = funcionarioViewModel,
                navController = navController
            )
        }
        composable("expediente") {
            ExpedienteScreen(
                viewModel = funcionarioViewModel,
                onVerDocumentos = { navController.navigate("documentosFuncionario") },
                onRegistrarDocumento = {
                    val id = funcionarioViewModel.funcionarioSeleccionado?.id
                    if (id != null) { viewModel.prepararRegistroParaFuncionario(id) }
                    navController.navigate("registro")
                },
                onVolver = { navController.popBackStack() }
            )
        }
        composable("documentosFuncionario") {
            ListaDocumentosScreen(
                viewModel = viewModel,
                funcionarioFiltroId = funcionarioViewModel.funcionarioSeleccionado?.id,
                onDocumentoClick = { documento ->
                    viewModel.seleccionarDocumento(documento)
                    navController.navigate("detalle")
                },
                onVolver = { navController.popBackStack() }
            )
        }
        composable("registro") {
            RegistroDocumentoScreen(
                viewModel = viewModel,// <- Posible línea faltante
                onDocumentoGuardado = {
                    val idUsuario = authViewModel.usuarioActual?.id ?: 0
                    val docNuevo = viewModel.documentoSeleccionado
                    if (docNuevo != null) {
                        trazabilidadViewModel.registrarAccion(
                            documentoId = docNuevo.id,
                            usuarioId = idUsuario,
                            accion = "CREACIÓN",
                            detalles = "Documento creado tipo: ${docNuevo.clasificacion::class.simpleName}"
                        )
                    }
                    navController.navigate("detalle")
                }
            )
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

            DetalleDocumentoScreen(
                viewModel = viewModel,
                onVolver = { navController.popBackStack() }
            )
        }
        composable(route = "documentos") {
            ListaDocumentosScreen(
                viewModel = viewModel, // (o documentoViewModel, según el nombre que uses aquí)
                funcionarioFiltroId = null, // <-- AGREGA ESTA LÍNEA
                onDocumentoClick = { documento ->
                    viewModel.seleccionarDocumento(documento)
                    navController.navigate(route = "detalle")
                },
                onVolver = { navController.popBackStack() }
            )
        }
        composable("trazabilidad") {
            TrazabilidadScreen(
                trazabilidadViewModel = trazabilidadViewModel,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}