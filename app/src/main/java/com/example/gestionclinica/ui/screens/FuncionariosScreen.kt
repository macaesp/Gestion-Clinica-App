package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.viewmodel.FuncionarioViewModel

@Composable
fun FuncionariosScreen(
    viewModel: FuncionarioViewModel,
    navController: NavController
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Directorio de Funcionarios", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(24.dp))

        // BUSCADOR
        OutlinedTextField(
            value = viewModel.busqueda,
            onValueChange = { viewModel.cambiarBusqueda(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Buscar funcionario") },
            placeholder = { Text("Nombre, RUT o cargo") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // SIN RESULTADOS
        if (viewModel.funcionariosFiltrados.isEmpty()) {
            Text(
                text = "No se encontraron funcionarios.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // LISTADO
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = viewModel.funcionariosFiltrados,
                    key = { funcionario -> funcionario.id }
                ) { funcionario ->
                    FuncionarioCard(
                        funcionario = funcionario,
                        onClick = {
                            viewModel.seleccionarFuncionario(funcionario)
                            navController.navigate("expediente")
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuncionarioCard(funcionario: Funcionario, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = funcionario.nombre, style = MaterialTheme.typography.titleMedium)
            Text(text = "RUT: ${funcionario.rut}", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Cargo: ${funcionario.cargo}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}