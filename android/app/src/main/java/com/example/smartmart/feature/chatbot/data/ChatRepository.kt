package com.example.smartmart.feature.chatbot.data

import com.example.smartmart.feature.chatbot.data.dto.ChatRequest
import com.example.smartmart.feature.chatbot.data.dto.ChatResponse

class ChatRepository(private val apiService: ChatApiService) {
    
    suspend fun sendMessage(message: String): Result<ChatResponse> {
        return try {
            val response = apiService.askQuestion(ChatRequest(question = message, top_k = 3))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Lỗi kết nối đến trợ lý AI: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Không thể kết nối đến Server AI. Vui lòng kiểm tra lại mạng!"))
        }
    }
}
