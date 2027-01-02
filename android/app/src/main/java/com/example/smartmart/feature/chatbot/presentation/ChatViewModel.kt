package com.example.smartmart.feature.chatbot.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.feature.chatbot.data.ChatRepository
import com.example.smartmart.feature.chatbot.data.dto.SourceDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MAX_QUESTION_LENGTH = 4000

data class ChatMessage(
    val text: String,
    val isFromUser: Boolean = false,
    val relatedProducts: List<SourceDocument> = emptyList()
)

data class ChatUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage("Xin chào! Bạn cần tư vấn món ăn hay tìm sản phẩm gì hôm nay?")
    ),
    val sending: Boolean = false,
    val addingProductId: Long? = null,
    val cartNotice: String? = null
)

class ChatViewModel(
    private val repository: ChatRepository,
    private val addItem: suspend (Long) -> Result<Unit>
) : ViewModel() {
    private val mutableState = MutableStateFlow(ChatUiState())
    val state = mutableState.asStateFlow()

    private var pendingQuestion: Job? = null
    private var pendingCart: Job? = null

    fun resetSession() {
        pendingQuestion?.cancel()
        pendingCart?.cancel()
        mutableState.value = ChatUiState()
    }

    fun sendMessage(userText: String) {
        val question = userText.trim()
        if (question.length !in 1..MAX_QUESTION_LENGTH || state.value.sending) return
        mutableState.update {
            it.copy(messages = it.messages + ChatMessage(question, isFromUser = true), sending = true)
        }
        pendingQuestion = viewModelScope.launch {
            val message = repository.sendMessage(question).fold(
                onSuccess = { ChatMessage(it.answer, relatedProducts = it.sources) },
                onFailure = { ChatMessage(it.message ?: "Không thể kết nối với trợ lý.") }
            )
            ensureActive()
            mutableState.update { it.copy(messages = it.messages + message, sending = false) }
        }
    }

    fun addToCart(productId: Long) {
        if (state.value.addingProductId != null || productId <= 0) return
        mutableState.update { it.copy(addingProductId = productId, cartNotice = null) }
        pendingCart = viewModelScope.launch {
            val notice = try {
                addItem(productId).getOrThrow()
                "Đã thêm 1 sản phẩm vào giỏ hàng."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                "Không thể thêm sản phẩm vào giỏ hàng. Vui lòng kiểm tra tồn kho và phiên đăng nhập."
            }
            ensureActive()
            mutableState.update { it.copy(addingProductId = null, cartNotice = notice) }
        }
    }

    fun dismissNotice() {
        mutableState.update { it.copy(cartNotice = null) }
    }
}
