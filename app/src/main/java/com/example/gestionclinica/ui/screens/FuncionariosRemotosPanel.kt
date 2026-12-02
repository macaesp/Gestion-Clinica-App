package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.ui.components.AppCard
import com.example.gestionclinica.viewmodel.FuncionariosRemotosViewModel
import com.example.gestionclinica.viewmodel.FuncionariosUiState

@Composable
fun FuncionariosRemotosPanel(
    filtrar: (List<Funcionario>) -> List<Funcionario>,
    viewModel: FuncionariosRemotosViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Datos de demostración", style = MaterialTheme.typography.labelLarge)
                        Text("Directorio de consulta · Solo lectura",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        when (val actual = estado) {
            FuncionariosUiState.Cargando -> item {
                AppCard {
                    Column(Modifier.fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp)
                        Text("Cargando funcionarios", style = MaterialTheme.typography.titleMedium)
                        Text("Estamos consultando el directorio. Espera un momento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            is FuncionariosUiState.Error -> item {
                EstadoDirectorio(Icons.Default.CloudOff, "No pudimos conectar",
                    "No fue posible actualizar el directorio. Comprueba tu conexión e inténtalo nuevamente.") {
                    Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reintentar")
                    }
                }
            }
            is FuncionariosUiState.Datos -> {
                val lista = filtrar(actual.funcionarios)
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Directorio", style = MaterialTheme.typography.titleMedium)
                            Text("${lista.size} funcionario(s)", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = viewModel::cargar) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Actualizar lista")
                        }
                    }
                }
                if (lista.isEmpty()) item {
                    EstadoDirectorio(Icons.Default.People, "Sin resultados",
                        "No hay funcionarios disponibles para tu búsqueda y permisos.")
                }
                items(lista, key = { it.id }) { funcionario -> FuncionarioCard(funcionario) }
            }
        }
    }
}

@Composable
private fun EstadoDirectorio(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    accion: @Composable (() -> Unit)? = null
) {
    AppCard {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
                Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp).size(28.dp))
            }
            Text(titulo, style = MaterialTheme.typography.titleLarge)
            Text(descripcion, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            accion?.invoke()
        }
    }
}
