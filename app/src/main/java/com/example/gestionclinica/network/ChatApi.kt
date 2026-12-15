package com.example.gestionclinica.network

import retrofit2.http.*

data class ChatLogin(val rut: String, val password: String)
data class ChatSession(val token: String, val userId: Long, val nombre: String)
data class ChatContact(val id: Long, val nombre: String, val rol: String)
data class ChatMessage(val id: Long, val senderId: Long, val recipientId: Long,
    val clientId: String, val texto: String, val createdAt: String)
data class ChatSend(val clientId: String, val texto: String)

interface ChatApi {
    @POST("chat/session")
    suspend fun login(@Body body: ChatLogin): ChatSession
    @DELETE("chat/session")
    suspend fun logout(@Header("Authorization") auth: String)
    @GET("chat/contacts")
    suspend fun contacts(@Header("Authorization") auth: String): List<ChatContact>
    @GET("chat/contacts/{peer}/messages")
    suspend fun messages(@Header("Authorization") auth: String, @Path("peer") peer: Long,
        @Query("after") after: Long): List<ChatMessage>
    @POST("chat/contacts/{peer}/messages")
    suspend fun send(@Header("Authorization") auth: String, @Path("peer") peer: Long,
        @Body body: ChatSend): ChatMessage
}
