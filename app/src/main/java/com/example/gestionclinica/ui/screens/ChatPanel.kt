package com.example.gestionclinica.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.gestionclinica.ui.components.ScreenHeader
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gestionclinica.model.Usuario
import com.example.gestionclinica.ui.components.AppCard
import com.example.gestionclinica.ui.components.InitialsAvatar
import com.example.gestionclinica.viewmodel.ChatViewModel
import kotlinx.coroutines.delay

@Composable
fun ChatPanel(usuario: Usuario, permitirBusqueda: Boolean = true, vm: ChatViewModel = viewModel(key = "chat-${usuario.id}")) {
    val state by vm.state.collectAsStateWithLifecycle()
    var password by remember { mutableStateOf("") }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val listState = rememberLazyListState()

    DisposableEffect(usuario.id) { onDispose { vm.disconnect() } }
    LaunchedEffect(lifecycle, state.connected, state.peer?.id) {
        if (state.connected) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) { vm.refresh(); delay(2000) }
        }
    }
    LaunchedEffect(state.messages.lastOrNull()?.id) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex)
    }
    BackHandler(state.peer != null) { vm.back() }

    Column(Modifier.fillMaxSize().imePadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!state.connected) {
            ScreenHeader("Consulta en línea", subtitle = "CMQ Salud")
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InitialsAvatar(name = usuario.nombre)
            Text("Conversa con el equipo", style = MaterialTheme.typography.titleLarge)
            Text("Usa la contraseña de tu cuenta para abrir tus conversaciones.",
                style = MaterialTheme.typography.bodyMedium)
            Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = password, onValueChange = { password = it },
                label = { Text("Contraseña") }, visualTransformation = PasswordVisualTransformation(),
                singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.login(usuario.rut, password); password = "" },
                enabled = !state.busy && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (state.busy) "Conectando…" else "Entrar al chat")
            }
            }
        } else {
            val peer = state.peer
            var buscar by remember(usuario.id) { mutableStateOf(false) }
            var busqueda by remember(usuario.id) { mutableStateOf("") }
            ScreenHeader(
                title = peer?.nombre ?: "Mensajes",
                subtitle = peer?.rol?.replace('_', ' ') ?: "Conversaciones",
                onBack = if (peer != null) ({ if (!state.sending) vm.back() }) else null,
                actions = {
                    if (permitirBusqueda && peer == null) BotonBusqueda(buscar, "Buscar contactos") {
                        buscar = !buscar
                        if (!buscar) busqueda = ""
                    }
                    if (peer == null) TextButton(onClick = vm::disconnect) {
                        Text("Salir")
                    }
                }
            )
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            if (peer == null) {
                if (permitirBusqueda && buscar) CampoBusqueda(busqueda, "Buscar por nombre o rol", { busqueda = it })
                val contacts = if (!permitirBusqueda) state.contacts else state.contacts.filter {
                    it.nombre.contains(busqueda, true) || it.rol.contains(busqueda, true)
                }
                if (contacts.isEmpty()) Text("No hay otras cuentas disponibles para esta búsqueda.")
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(contacts, key = { it.id }) { contact ->
                        AppCard(onClick = { vm.select(contact) }) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                InitialsAvatar(name = contact.nombre)
                                Column(Modifier.weight(1f)) {
                                    Text(contact.nombre, style = MaterialTheme.typography.titleMedium)
                                    Text(contact.rol.replace('_', ' '), style = MaterialTheme.typography.bodySmall)
                                    Text("Abrir conversación", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (!state.loading && state.messages.isEmpty()) Text("Aún no hay mensajes. Escribe para iniciar la conversación.")
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(state.messages, key = { it.id }) { message ->
                        val mine = message.senderId == state.myId
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Surface(shape = MaterialTheme.shapes.large,
                                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.widthIn(max = 300.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(message.texto)
                                    Text(if (mine) "Tú · Guardado" else peer.nombre,
                                        style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = state.draft, onValueChange = vm::draft,
                        placeholder = { Text("Escribe un mensaje") }, modifier = Modifier.weight(1f),
                        maxLines = 4, enabled = !state.sending)
                    Button(onClick = vm::send, enabled = state.draft.isNotBlank() && !state.sending) {
                        Text(if (state.sending) "…" else "Enviar")
                    }
                }
            }
            }
        }
    }
}
