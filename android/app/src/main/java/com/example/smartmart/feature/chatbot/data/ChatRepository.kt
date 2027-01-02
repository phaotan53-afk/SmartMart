package com.example.smartmart.feature.chatbot.data

import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.feature.chatbot.data.dto.ChatRequest
import com.example.smartmart.feature.chatbot.data.dto.ChatResponse
import java.text.NumberFormat
import java.util.Locale
import retrofit2.HttpException

/** FastAPI trả trực tiếp câu trả lời và danh sách sản phẩm. */
class ChatRepository(private val apiService: ChatApiService) {
    suspend fun sendMessage(message: String): Result<ChatResponse> {
        val fallback = "Trợ lý chưa thể trả lời. Vui lòng thử lại."
        return try {
            val response = apiService.askQuestion(ChatRequest(question = message.trim()))
            if (!response.isSuccessful) throw HttpException(response)
            val body = checkNotNull(response.body())
            val answer = boldText.replace(body.answer, "$1").trim()
            check(answer.isNotEmpty())
            val valid = body.sources.filter {
                it.productId > 0 && it.productName.isNotBlank() && it.snippet.isNotBlank()
            }.distinctBy { it.productId }

            // Kết quả gần nhất của Chroma có thể khác sản phẩm Gemini đang tư vấn.
            val mentioned = valid.filter { answer.contains(it.productName.trim(), ignoreCase = true) }
            val suggestions = mentioned.ifEmpty { valid }.map { item ->
                item.copy(snippet = formatPrice(item.snippet))
            }
            Result.success(ChatResponse(answer, suggestions))
        } catch (error: Exception) {
            val reason = ApiErrorHandler.getMessage(error, fallback)
            Result.failure(IllegalStateException(reason, error))
        }
    }

    private fun formatPrice(snippet: String): String {
        val price = rawPrice.find(snippet) ?: return snippet
        val amount = price.groupValues[1].toBigDecimalOrNull() ?: return snippet
        val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(amount)
        return snippet.replaceRange(price.range, "Giá: $formatted đ")
    }

    private companion object {
        val boldText = Regex("""\*\*([^*\n]+)\*\*""")
        val rawPrice = Regex("""^Giá:\s*(\d+(?:\.\d{1,2})?)\s*đ""")
    }
}
