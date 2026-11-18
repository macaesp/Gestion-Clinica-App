package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.ui.components.EmptyState
import com.example.gestionclinica.ui.components.InfoRow
import com.example.gestionclinica.ui.components.ScreenHeader
import com.example.gestionclinica.ui.components.SectionCard

@Composable
fun PerfilFuncionarioScreen(
    funcionario: Funcionario?,
    onVolver: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Mi perfil",
            subtitle = "Mis datos personales y laborales",
            onBack = onVolver
        )

        if (funcionario == null) {
            EmptyState(
                icon = Icons.Default.Person,
                title = "Perfil no disponible",
                message = "No encontramos un expediente asociado a tu cuenta."
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard(title = "Datos personales") {
                InfoRow("Nombre", funcionario.nombre)
                InfoRow("RUT", funcionario.rut)
                InfoRow("ID de expediente", "#${funcionario.id}")
            }

            SectionCard(title = "Datos laborales") {
                InfoRow("Centro de salud", funcionario.centroSalud)
                InfoRow("Cargo", funcionario.cargo)
                InfoRow("Profesión", funcionario.profesion)
                InfoRow("Tipo de contrato", funcionario.tipoContrato)
                InfoRow("Fecha de ingreso", funcionario.fechaIngreso)
                InfoRow("Situación contractual", funcionario.situacionContractual)
                InfoRow("Estado", funcionario.estado)
            }
        }
    }
}
