package com.example.gestionclinica.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.network.*
import com.example.gestionclinica.repository.ChatGateway
import com.example.gestionclinica.repository.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.util.UUID

data class ChatUiState(
    val connected: Boolean = false, val myId: Long = 0,
    val contacts: List<ChatContact> = emptyList(), val peer: ChatContact? = null,
    val messages: List<ChatMessage> = emptyList(), val draft: String = "",
    val busy: Boolean = false, val sending: Boolean = false, val loading: Boolean = false,
    val error: String? = null
)

class ChatViewModel(private val repository: ChatGateway = ChatRepository()) : ViewModel() {
    private val mutable = MutableStateFlow(ChatUiState())
    val state = mutable.asStateFlow()
    private var session: ChatSession? = null
    private var pending: Pair<Long, ChatSend>? = null
    private var generation = 0
    private var refreshing = false

    fun login(rut: String, password: String) {
        if (mutable.value.busy || password.isBlank()) return
        val version = generation
        mutable.value = mutable.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val result = repository.login(rut, password)
                if (version != generation) { repository.logout(result); return@launch }
                session = result
                mutable.value = ChatUiState(connected = true, myId = result.userId)
                refresh()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (version == generation) mutable.value = mutable.value.copy(error =
                    if (e is HttpException && e.code() == 401) "Contraseña incorrecta o cuenta no disponible en el chat."
                    else if (e is HttpException && e.code() == 429) "Espera un minuto antes de volver a intentarlo."
                    else "No se pudo conectar al chat. Comprueba que el servidor esté iniciado.")
            } finally { if (version == generation) mutable.value = mutable.value.copy(busy = false) }
        }
    }

    fun select(peer: ChatContact) {
        pending = null
        mutable.value = mutable.value.copy(peer = peer, messages = emptyList(), draft = "", loading = true, error = null)
    }
    fun back() {
        mutable.value = mutable.value.copy(peer = null, messages = emptyList(), draft = "", loading = false, error = null)
        pending = null
    }
    fun draft(text: String) {
        if (mutable.value.sending) return
        if (text.length <= 2000) {
            if (text.trim() != pending?.second?.texto) pending = null
            mutable.value = mutable.value.copy(draft = text)
        }
    }

    suspend fun refresh() {
        val active = session ?: return
        if (refreshing) return
        refreshing = true
        val peer = mutable.value.peer
        try {
            val contacts = repository.contacts(active)
            if (session != active) return
            mutable.value = mutable.value.copy(contacts = contacts)
            if (peer != null && mutable.value.peer?.id == peer.id) {
                var after = mutable.value.messages.maxOfOrNull { it.id } ?: 0
                do {
                    val page = repository.messages(active, peer.id, after)
                    if (session != active || mutable.value.peer?.id != peer.id) return
                    mutable.value = mutable.value.copy(messages =
                        (mutable.value.messages + page).distinctBy { it.id }.sortedBy { it.id }, loading = false, error = null)
                    after = page.lastOrNull()?.id ?: after
                } while (page.size == 100)
            } else if (mutable.value.peer == null) mutable.value = mutable.value.copy(error = null)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { if (session == active) failure(e, "Sin conexión. Intentaremos actualizar nuevamente.") }
        finally { refreshing = false }
    }

    fun send() {
        val active = session ?: return
        val peer = mutable.value.peer ?: return
        val text = mutable.value.draft.trim()
        if (text.isEmpty() || mutable.value.sending) return
        val request = pending?.takeIf { it.first == peer.id && it.second.texto == text }?.second
            ?: ChatSend(UUID.randomUUID().toString(), text)
        pending = peer.id to request
        mutable.value = mutable.value.copy(sending = true, error = null)
        viewModelScope.launch {
            try {
                val result = repository.send(active, peer.id, request)
                if (session == active && mutable.value.peer?.id == peer.id) {
                    mutable.value = mutable.value.copy(messages =
                        (mutable.value.messages + result).distinctBy { it.id }.sortedBy { it.id }, draft = "")
                    pending = null
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (session == active && mutable.value.peer?.id == peer.id)
                    failure(e, "No se confirmó el envío. Pulsa Enviar para reintentar.")
            } finally { if (session == active) mutable.value = mutable.value.copy(sending = false) }
        }
    }
    private fun failure(e: Exception, message: String) {
        if (e is HttpException && e.code() == 401) {
            session = null; generation++; pending = null
            mutable.value = ChatUiState(error = "Tu sesión terminó. Ingresa nuevamente tu contraseña.")
        } else mutable.value = mutable.value.copy(loading = false, error =
            if (e is HttpException && e.code() == 404) "Esta cuenta ya no está disponible." else message)
    }
    fun disconnect() {
        val old = session
        generation++; session = null; pending = null
        mutable.value = ChatUiState()
        if (old != null) viewModelScope.launch {
            try { repository.logout(old) } catch (e: CancellationException) { throw e } catch (_: Exception) {}
        }
    }
}
