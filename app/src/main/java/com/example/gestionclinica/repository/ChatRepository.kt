package com.example.gestionclinica.repository

import com.example.gestionclinica.network.*

interface ChatGateway {
    suspend fun login(rut: String, password: String): ChatSession
    suspend fun contacts(session: ChatSession): List<ChatContact>
    suspend fun messages(session: ChatSession, peer: Long, after: Long): List<ChatMessage>
    suspend fun send(session: ChatSession, peer: Long, request: ChatSend): ChatMessage
    suspend fun logout(session: ChatSession)
}

class ChatRepository(private val api: ChatApi = RetrofitClient.chatApi) : ChatGateway {
    override suspend fun login(rut: String, password: String) = api.login(ChatLogin(rut, password))
    override suspend fun contacts(session: ChatSession) = api.contacts("Bearer ${session.token}")
    override suspend fun messages(session: ChatSession, peer: Long, after: Long) =
        api.messages("Bearer ${session.token}", peer, after)
    override suspend fun send(session: ChatSession, peer: Long, request: ChatSend) =
        api.send("Bearer ${session.token}", peer, request)
    override suspend fun logout(session: ChatSession) = api.logout("Bearer ${session.token}")
}
