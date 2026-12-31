package com.example.smartmart.feature.chatbot.data

import com.example.smartmart.feature.chatbot.data.dto.ChatRequest
import com.example.smartmart.feature.chatbot.data.dto.ChatResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ChatApiService {
    @POST("api/rag/chat")
    suspend fun askQuestion(@Body request: ChatRequest): Response<ChatResponse>
}
