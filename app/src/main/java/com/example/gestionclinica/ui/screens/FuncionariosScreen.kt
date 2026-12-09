package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.FilterChip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.ui.components.AppCard
import com.example.gestionclinica.ui.components.EmptyState
import com.example.gestionclinica.ui.components.InitialsAvatar
import com.example.gestionclinica.ui.components.ScreenHeader
import com.example.gestionclinica.ui.components.StatusChip
import com.example.gestionclinica.viewmodel.FuncionarioViewModel

@Composable
fun FuncionariosScreen(
    viewModel: FuncionarioViewModel,
    onFuncionarioClick: (Funcionario) -> Unit,
    onVolver: (() -> Unit)? = null,
    onAgregar: (() -> Unit)? = null,
    usuario: com.example.gestionclinica.model.Usuario? = null
) {
    var consultaRemota by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "Funcionarios",
                subtitle = "CMQ Salud · Gestión documental",
                onBack = onVolver
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                FilterChip(selected = !consultaRemota, onClick = { consultaRemota = false }, label = { Text("En este dispositivo") })
                FilterChip(selected = consultaRemota, onClick = { consultaRemota = true }, label = { Text("Consulta en línea") })
            }
            OutlinedTextField(
                value = viewModel.busqueda,
                onValueChange = { viewModel.cambiarBusqueda(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                placeholder = { Text(if (consultaRemota) "Buscar por nombre o rol" else "Buscar por nombre, RUT o cargo") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (viewModel.busqueda.isNotEmpty()) {
                        IconButton(onClick = { viewModel.limpiarBusqueda() }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (consultaRemota) {
                if (usuario != null) ChatPanel(usuario = usuario, busqueda = viewModel.busqueda)
                else Text("Inicia sesión para conversar con el equipo.")
            } else {
                val lista = viewModel.funcionariosFiltrados

                if (lista.isEmpty()) {
                    EmptyState(
                        icon = Icons.Default.People,
                        title = "Sin resultados",
                        message = "No se encontraron funcionarios con esa búsqueda."
                    )
                } else {
                    Text(
                        text = "${lista.size} funcionario(s) · Expedientes locales",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = lista, key = { it.id }) { funcionario ->
                            FuncionarioCard(
                                funcionario = funcionario,
                                onClick = { onFuncionarioClick(funcionario) }
                            )
                        }
                    }
                }
            }
        }

        if (onAgregar != null && !consultaRemota) {
            ExtendedFloatingActionButton(
                onClick = onAgregar,
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Nuevo funcionario") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            )
        }
    }
}

@Composable
internal fun FuncionarioCard(funcionario: Funcionario, onClick: (() -> Unit)? = null) {
    AppCard(onClick = onClick) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = funcionario.nombre)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(funcionario.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(funcionario.cargo, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(funcionario.centroSalud, style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("RUT ${funcionario.rut}", modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusChip(text = funcionario.estado)
            }
            if (onClick != null) Text("Ver expediente", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}
