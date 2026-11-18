package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gestionclinica.data.SolicitudCambioEntity
import com.example.gestionclinica.data.toDocumento
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.repository.EstadoSolicitudCambio
import com.example.gestionclinica.ui.components.AppCard
import com.example.gestionclinica.ui.components.InfoRow
import com.example.gestionclinica.ui.components.ScreenHeader
import com.example.gestionclinica.ui.components.StatusChip
import com.example.gestionclinica.ui.components.nombreCategoria
import com.example.gestionclinica.ui.components.resumen
import com.example.gestionclinica.viewmodel.SolicitudCambioViewModel

@Composable
fun SolicitudesCambioScreen(
    usuario: Usuario,
    viewModel: SolicitudCambioViewModel,
    documentos: List<Documento>,
    funcionarios: List<Funcionario>,
    onVolver: () -> Unit,
    onCorregir: (SolicitudCambioEntity) -> Unit
) {
    val propias = viewModel.solicitudes.filter {
        it.solicitanteId == usuario.id &&
            viewModel.puedeVerSolicitud(usuario, it, documentos, funcionarios)
    }
    val paraRevisar = viewModel.solicitudes.filter {
        viewModel.puedeRevisar(usuario, it, documentos, funcionarios)
    }
    val observaciones = remember { mutableStateMapOf<Int, String>() }
    val puedeRevisar = usuario.rol == RolUsuario.JEFATURA ||
        usuario.rol == RolUsuario.RECURSOS_HUMANOS

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (puedeRevisar) "Solicitudes de cambio" else "Mis solicitudes",
            subtitle = "Cambios de documentos sujetos a revisión",
            onBack = onVolver
        )
        viewModel.mensaje?.let { mensaje ->
            Text(
                mensaje,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 20.dp,
                vertical = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Mis solicitudes", style = MaterialTheme.typography.titleMedium) }
            if (propias.isEmpty()) {
                item { Text("No tienes solicitudes de cambio.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(propias, key = { "propia_${it.id}" }) { solicitud ->
                    val documento = documentos.firstOrNull { it.id == solicitud.documentoId }
                    val funcionario = funcionarios.firstOrNull { it.id == solicitud.propuesta.funcionarioId }
                    SolicitudCard(
                        solicitud = solicitud,
                        documento = documento,
                        funcionarioNombre = funcionario?.nombre ?: "Expediente #${solicitud.propuesta.funcionarioId}",
                        observacion = null,
                        onObservacion = {},
                        puedeRevisar = false,
                        procesando = viewModel.procesando,
                        onAprobar = {},
                        onRechazar = {},
                        onCorregir = { onCorregir(solicitud) }
                    )
                }
            }

            if (puedeRevisar) {
                item { Text("Pendientes de revisión", style = MaterialTheme.typography.titleMedium) }
                if (paraRevisar.isEmpty()) {
                    item { Text("No hay solicitudes pendientes para revisar.", style = MaterialTheme.typography.bodyMedium) }
                } else {
                    items(paraRevisar, key = { "revision_${it.id}" }) { solicitud ->
                        val documento = documentos.firstOrNull { it.id == solicitud.documentoId }
                        val funcionario = funcionarios.firstOrNull { it.id == solicitud.propuesta.funcionarioId }
                        SolicitudCard(
                            solicitud = solicitud,
                            documento = documento,
                            funcionarioNombre = funcionario?.nombre ?: "Expediente #${solicitud.propuesta.funcionarioId}",
                            observacion = observaciones[solicitud.id].orEmpty(),
                            onObservacion = { observaciones[solicitud.id] = it },
                            puedeRevisar = true,
                            procesando = viewModel.procesando,
                            onAprobar = { comentario ->
                                viewModel.aprobar(usuario, solicitud, comentario, documentos, funcionarios)
                            },
                            onRechazar = { motivo ->
                                viewModel.rechazar(usuario, solicitud, motivo, documentos, funcionarios)
                            },
                            onCorregir = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SolicitudCard(
    solicitud: SolicitudCambioEntity,
    documento: Documento?,
    funcionarioNombre: String,
    observacion: String?,
    onObservacion: (String) -> Unit,
    puedeRevisar: Boolean,
    procesando: Boolean,
    onAprobar: (String) -> Unit,
    onRechazar: (String) -> Unit,
    onCorregir: () -> Unit
) {
    val propuesta = solicitud.propuesta.toDocumento(solicitud.documentoId)
    AppCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Documento #${solicitud.documentoId} · $funcionarioNombre",
                style = MaterialTheme.typography.titleSmall
            )
            StatusChip(solicitud.estado)
            Text("Solicitada: ${solicitud.fechaSolicitud}", style = MaterialTheme.typography.bodySmall)
            InfoRow("Motivo", solicitud.motivo)
            InfoRow("Campos afectados", solicitud.camposAfectados)
            InfoRow("Propuesta", resumen(propuesta))
            if (documento != null) InfoRow("Versión vigente", resumen(documento))
            solicitud.observacionRevision?.takeIf { it.isNotBlank() }?.let {
                InfoRow("Observación de revisión", it)
            }

            if (solicitud.estado == EstadoSolicitudCambio.RECHAZADA.name && !puedeRevisar) {
                Button(onClick = onCorregir, modifier = Modifier.fillMaxWidth()) {
                    Text("Corregir y reenviar")
                }
            }

            if (puedeRevisar && solicitud.estado == EstadoSolicitudCambio.PENDIENTE.name) {
                var texto by remember(solicitud.id, observacion) {
                    mutableStateOf(observacion.orEmpty())
                }
                OutlinedTextField(
                    value = texto,
                    onValueChange = {
                        texto = it
                        onObservacion(it)
                    },
                    label = { Text("Observación (obligatoria al rechazar)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAprobar(texto) },
                        enabled = !procesando,
                        modifier = Modifier.weight(1f)
                    ) { Text("Aprobar") }
                    OutlinedButton(
                        onClick = { onRechazar(texto) },
                        enabled = !procesando && texto.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Rechazar") }
                }
            }
        }
    }
}

private fun resumen(documento: Documento): String = buildString {
    append(documento.clasificacion.nombreCategoria())
    documento.clasificacion.resumen()?.takeIf { it.isNotBlank() }?.let {
        append(" · ")
        append(it)
    }
    append(" · Estado: ")
    append(documento.estado)
}
