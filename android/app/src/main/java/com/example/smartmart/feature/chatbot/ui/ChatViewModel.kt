package com.example.smartmart.feature.chatbot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.feature.chatbot.data.ChatRepository
import com.example.smartmart.feature.chatbot.data.dto.SourceDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Model cho từng tin nhắn hiển thị trên UI
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val isLoading: Boolean = false,
    val relatedProducts: List<SourceDocument> = emptyList()
)

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Xin chào! Mình là trợ lý ảo SmartMart. Bạn cần tư vấn món ăn hay tìm sản phẩm gì hôm nay?",
                isFromUser = false
            )
        )
    )
    val messages = _messages.asStateFlow()

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        // 1. Hiển thị tin nhắn của user
        val userMsg = ChatMessage(text = userText, isFromUser = true)
        
        // 2. Hiển thị tin nhắn "Đang gõ..." của AI
        val loadingId = java.util.UUID.randomUUID().toString()
        val loadingMsg = ChatMessage(id = loadingId, text = "Đang suy nghĩ...", isFromUser = false, isLoading = true)
        
        _messages.value = _messages.value + listOf(userMsg, loadingMsg)

        // 3. Gọi API ngầm
        viewModelScope.launch {
            repository.sendMessage(userText).fold(
                onSuccess = { response ->
                    // Xóa tin nhắn loading và thêm tin nhắn thật của AI
                    _messages.value = _messages.value.filter { it.id != loadingId } + 
                        ChatMessage(
                            text = response.answer, 
                            isFromUser = false,
                            relatedProducts = response.sources
                        )
                },
                onFailure = { error ->
                    _messages.value = _messages.value.filter { it.id != loadingId } + 
                        ChatMessage(
                            text = error.message ?: "Xin lỗi, hiện tại tôi đang gặp sự cố kết nối.", 
                            isFromUser = false
                        )
                }
            )
        }
    }
}
