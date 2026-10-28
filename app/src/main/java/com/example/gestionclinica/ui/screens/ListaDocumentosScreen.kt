package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.viewmodel.DocumentoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaDocumentosScreen(
    viewModel: DocumentoViewModel,
    funcionarioFiltroId: Int?,
    onDocumentoClick: (Documento) -> Unit,
    onVolver: () -> Unit
) {
    // 1. Cargamos los datos desde Room de forma asíncrona al abrir la pantalla
    LaunchedEffect(funcionarioFiltroId) {
        if (funcionarioFiltroId != null) {
            viewModel.cargarDocumentosFuncionario(funcionarioFiltroId)
        }
    }

    // 2. Leemos la lista directamente del estado del ViewModel
    val documentosMostrados = viewModel.documentos

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Documentos del Funcionario") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (documentosMostrados.isEmpty()) {
                Text(
                    text = "No se encontraron documentos registrados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = documentosMostrados,
                        key = { doc -> doc.id }
                    ) { documento ->
                        Card(
                            onClick = { onDocumentoClick(documento) },
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "ID: ${documento.id} - ${documento.clasificacion::class.simpleName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(text = "Fecha de Carga: ${documento.fechaCarga}", style = MaterialTheme.typography.bodyMedium)
                                Text(text = "Estado: ${documento.estado}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}