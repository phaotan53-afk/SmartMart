package com.example.smartmart.feature.chatbot

import com.example.smartmart.feature.chatbot.data.ChatApiService
import com.example.smartmart.feature.chatbot.data.ChatRepository
import com.example.smartmart.feature.chatbot.data.dto.ChatRequest
import com.example.smartmart.feature.chatbot.data.dto.ChatResponse
import com.example.smartmart.feature.chatbot.data.dto.SourceDocument
import com.example.smartmart.feature.chatbot.presentation.ChatUiState
import com.example.smartmart.feature.chatbot.presentation.ChatViewModel
import com.google.gson.Gson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun chatUsesRagContractAndAddsSuggestedItemOnlyOnce() = runTest(dispatcher) {
        val gson = Gson()
        val api = object : ChatApiService {
            override suspend fun askQuestion(request: ChatRequest): Response<ChatResponse> {
                assertEquals("Sữa", request.question)
                assertTrue(gson.toJson(request).contains("\"top_k\":3"))
                val json = """{"answer":"Có sữa","sources":[
                    {"product_id":17,"product_name":"Sữa","score":0.8,"snippet":"10.000đ"}
                ]}"""
                return Response.success(gson.fromJson(json, ChatResponse::class.java))
            }
        }
        val finished = CompletableDeferred<Unit>()
        val added = mutableListOf<Long>()
        val chat = ChatViewModel(ChatRepository(api)) {
            added.add(it)
            Result.success(finished.await())
        }
        chat.sendMessage("   ")
        chat.sendMessage(" Sữa ")
        chat.sendMessage("Tin trùng")
        runCurrent()
        val messages = chat.state.value.messages
        assertEquals(3, messages.size)
        assertEquals("Có sữa", messages.last().text)
        val product = messages.last().relatedProducts.single()
        assertEquals("Sữa", product.productName)
        chat.addToCart(product.productId)
        chat.addToCart(product.productId)
        runCurrent()
        assertEquals(listOf(17L), added)
        finished.complete(Unit)
        runCurrent()
        assertNull(chat.state.value.addingProductId)
        assertTrue(chat.state.value.cartNotice.orEmpty().contains("Đã thêm"))
        chat.dismissNotice()
        assertNull(chat.state.value.cartNotice)
    }

    @Test
    fun networkFailureEndsLoadingAndHidesTechnicalDetails() = runTest(dispatcher) {
        val api = object : ChatApiService {
            override suspend fun askQuestion(request: ChatRequest): Response<ChatResponse> =
                throw java.io.IOException("private diagnostics")
        }
        val chat = ChatViewModel(ChatRepository(api)) { Result.success(Unit) }
        chat.sendMessage("Sữa")
        runCurrent()
        assertFalse(chat.state.value.sending)
        assertFalse(chat.state.value.messages.last().text.contains("diagnostics"))
    }

    private fun api(reply: suspend () -> ChatResponse) = object : ChatApiService {
        override suspend fun askQuestion(request: ChatRequest): Response<ChatResponse> =
            Response.success(reply())
    }

    @Test
    fun logoutCancelsPendingRequestsAndClearsHistory() = runTest(dispatcher) {
        val answer = CompletableDeferred<ChatResponse>()
        val cart = CompletableDeferred<Unit>()
        val chat = ChatViewModel(ChatRepository(api { answer.await() })) { Result.success(cart.await()) }
        chat.sendMessage("Tin riêng")
        chat.addToCart(7)
        runCurrent()
        assertTrue(chat.state.value.sending)
        assertEquals(7L, chat.state.value.addingProductId)
        chat.resetSession()
        answer.complete(ChatResponse("Trả lời muộn", emptyList()))
        cart.complete(Unit)
        runCurrent()
        assertEquals(ChatUiState(), chat.state.value)
    }

    @Test
    fun rejectInvalidInputAndDeduplicateSources() = runTest(dispatcher) {
        val item = SourceDocument(7, "Sữa", 0.8, "32.000 đ")
        var calls = 0
        val service = api {
            calls++
            ChatResponse("Có sữa", listOf(item, item, item.copy(productId = 0), item.copy(productName = "")))
        }
        val chat = ChatViewModel(ChatRepository(service)) { error("unexpected cart request") }
        chat.sendMessage("x".repeat(4001))
        chat.addToCart(-1)
        runCurrent()
        assertEquals(ChatUiState(), chat.state.value)
        assertEquals(0, calls)
        chat.sendMessage("x".repeat(4000))
        runCurrent()
        assertEquals(1, calls)
        assertEquals(listOf(item), chat.state.value.messages.last().relatedProducts)
    }

    @Test
    fun emptyAnswerAndCartFailureAreRecoverable() = runTest(dispatcher) {
        val chat = ChatViewModel(ChatRepository(api { ChatResponse(" ", emptyList()) })) {
            throw java.io.IOException("private diagnostics")
        }
        chat.sendMessage("Test")
        chat.addToCart(7)
        runCurrent()
        assertFalse(chat.state.value.sending)
        assertTrue(chat.state.value.messages.last().text.isNotBlank())
        assertNull(chat.state.value.addingProductId)
        assertFalse(chat.state.value.cartNotice.orEmpty().contains("diagnostics"))
        assertNotNull(chat.state.value.cartNotice)
    }

    @Test
    fun priceAnswerShowsOnlyTheNamedProductEvenWhenRetrievalRanksItSecond() = runTest(dispatcher) {
        val milk = SourceDocument(2, "Sữa tươi 1 lít", 0.7, "Giá: 32000.0đ - Danh mục: Đồ uống")
        val noodles = SourceDocument(1, "Mì ăn liền", 0.8, "Giá: 4500.0đ")
        val repository = ChatRepository(api {
            ChatResponse("Sữa tươi 1 lít giá **32.000đ / hộp**.", listOf(noodles, milk))
        })
        val reply = repository.sendMessage("Sua tuoi 1 lit gia bao nhieu").getOrThrow()
        assertEquals("Sữa tươi 1 lít giá 32.000đ / hộp.", reply.answer)
        assertEquals(2L, reply.sources.single().productId)
        assertEquals("Giá: 32.000 đ - Danh mục: Đồ uống", reply.sources.single().snippet)
    }

    @Test
    fun generalAdvicePreservesSourceOrderAndFormattedPrices() = runTest(dispatcher) {
        val products = listOf(
            SourceDocument(1, "Mì ăn liền", 0.8, "Giá: 4.500 đ"),
            SourceDocument(2, "Sữa tươi 1 lít", 0.7, "Giá: 32.000 đ")
        )
        val repository = ChatRepository(api { ChatResponse("Bạn có thể xem các món dưới đây.", products) })
        assertEquals(products, repository.sendMessage("Gợi ý món ăn").getOrThrow().sources)
    }
}
