package com.example.smartmart.feature.order

import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.feature.order.data.OrderApiService
import com.example.smartmart.feature.order.data.OrderRepository
import com.example.smartmart.feature.order.domain.OrderPageDto
import com.example.smartmart.feature.order.presentation.CustomerOrderViewModel
import com.example.smartmart.testutil.OrderTestFixtures
import java.net.SocketTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Kiểm tra lịch sử đơn hàng, phân trang và lọc theo trạng thái (SWA-31).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OrderHistoryUnitTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var gateway: OrderTestFixtures.FakeCustomerOrderGateway
    private lateinit var viewModel: CustomerOrderViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        gateway = OrderTestFixtures.FakeCustomerOrderGateway()
        viewModel = CustomerOrderViewModel(gateway)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun tc01HttpContractGetCustomerOrdersSendsCorrectQueryParameters() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.responseJson = """
            {
              "success": true,
              "message": "Lấy lịch sử mua hàng thành công",
              "data": {
                "content": [
                  {
                    "orderId": 101,
                    "orderCode": "SM-DEMO-0001",
                    "orderStatus": "DELIVERED",
                    "paymentStatus": "PAID",
                    "paymentMethod": "COD",
                    "subtotal": 69000.00,
                    "discountAmount": 6900.00,
                    "shippingFee": 15000.00,
                    "totalAmount": 77100.00,
                    "shippingAddress": "123 Đường Nguyễn Huệ, Quy Nhơn, Gia Lai",
                    "customerNote": null,
                    "createdAt": "2026-12-13T10:00:00",
                    "items": []
                  }
                ],
                "currentPage": 1,
                "totalPages": 3,
                "totalElements": 25,
                "size": 10,
                "first": false,
                "last": false,
                "empty": false
              }
            }
        """.trimIndent()

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrders(page = 1, size = 10, status = " delivered ")

        assertTrue(result.isSuccess)
        val reqUrl = server.lastRequest!!.url
        assertEquals("GET", server.lastRequest!!.method)
        assertEquals("/api/orders", reqUrl.encodedPath)
        assertEquals("1", reqUrl.queryParameter("page"))
        assertEquals("10", reqUrl.queryParameter("size"))
        assertEquals("DELIVERED", reqUrl.queryParameter("status"))

        val pageData = result.getOrThrow()
        assertEquals(1, pageData.currentPage)
        assertEquals(3, pageData.totalPages)
        assertEquals(25L, pageData.totalElements)
        assertEquals("SM-DEMO-0001", pageData.content.first().orderCode)
    }

    @Test
    fun tc02ViewModelLoadOrderHistoryEmitsSuccessWithOrders() {
        viewModel.loadOrderHistory(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderHistoryState.value
        assertTrue(state is UiState.Success)
        val page = (state as UiState.Success).data
        assertEquals(1, page.content.size)
        assertEquals("SM-DEMO-0001", page.content[0].orderCode)
    }

    @Test
    fun tc03ViewModelLoadOrderHistoryHandlesEmptyOrderList() {
        gateway.historyResult = Result.success(
            OrderPageDto(
                content = emptyList(),
                currentPage = 0,
                totalPages = 0,
                totalElements = 0L,
                size = 10,
                first = true,
                last = true,
                empty = true
            )
        )

        viewModel.loadOrderHistory(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderHistoryState.value as UiState.Success
        assertTrue(state.data.content.isEmpty())
        assertTrue(state.data.empty)
    }

    @Test
    fun tc04ViewModelSelectStatusFilterResetsPageToZeroAndNormalizesFilter() {
        viewModel.selectStatusFilter("  shipping ")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.lastRequestedPage)
        assertEquals("SHIPPING", gateway.lastRequestedStatus)
        assertEquals("SHIPPING", viewModel.selectedStatusFilter.value)
    }

    @Test
    fun tc05ViewModelSelectAllFilterPassesNullStatusToBackend() {
        viewModel.selectStatusFilter("PENDING")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectStatusFilter(null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(gateway.lastRequestedStatus)
        assertNull(viewModel.selectedStatusFilter.value)
    }

    @Test
    fun tc06ViewModelNextPageAdvancesWhenMorePagesExist() {
        gateway.historyResult = Result.success(
            OrderPageDto(
                content = listOf(OrderTestFixtures.sampleCustomerOrder()),
                currentPage = 0,
                totalPages = 2,
                totalElements = 12L,
                size = 10,
                first = true,
                last = false,
                empty = false
            )
        )
        viewModel.loadOrderHistory(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        gateway.historyResult = Result.success(
            OrderPageDto(
                content = listOf(OrderTestFixtures.sampleCustomerOrder(orderId = 102L)),
                currentPage = 1,
                totalPages = 2,
                totalElements = 12L,
                size = 10,
                first = false,
                last = true,
                empty = false
            )
        )
        viewModel.nextPage()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.lastRequestedPage)
        assertEquals(1, viewModel.currentPage.value)
    }

    @Test
    fun tc07ViewModelNextPageDoesNotCallApiWhenAlreadyAtLastPage() {
        viewModel.loadOrderHistory(page = 0) // totalPages = 1, last = true
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, gateway.historyCalls)

        viewModel.nextPage()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.historyCalls)
    }

    @Test
    fun tc08ViewModelPreviousPageGoesBackWhenNotFirstPage() {
        gateway.historyResult = Result.success(
            OrderPageDto(
                content = listOf(OrderTestFixtures.sampleCustomerOrder()),
                currentPage = 1,
                totalPages = 2,
                totalElements = 15L,
                size = 10,
                first = false,
                last = true,
                empty = false
            )
        )
        viewModel.loadOrderHistory(page = 1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.previousPage()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.lastRequestedPage)
    }

    @Test
    fun tc09ViewModelPreviousPageDoesNotCallApiAtPageZero() {
        viewModel.loadOrderHistory(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, gateway.historyCalls)

        viewModel.previousPage()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.historyCalls)
    }

    @Test
    fun tc10ViewModelRejectsNegativePageAndInvalidStatus() {
        viewModel.loadOrderHistory(page = -1)
        assertTrue(viewModel.orderHistoryState.value is UiState.Error)
        assertEquals(0, gateway.historyCalls)

        viewModel.loadOrderHistory(page = 0, status = "INVALID_STATUS")
        val state = viewModel.orderHistoryState.value as UiState.Error
        assertEquals("Bộ lọc trạng thái không hợp lệ.", state.message)
        assertEquals(0, gateway.historyCalls)
    }

    @Test
    fun tc11RepositoryRejectsInvalidPageSizeBounds() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))

        val zeroSize = repository.getCustomerOrders(page = 0, size = 0)
        val overSize = repository.getCustomerOrders(page = 0, size = 101)

        assertTrue(zeroSize.isFailure)
        assertTrue(overSize.isFailure)
        assertNull(server.lastRequest)
    }

    @Test
    fun tc12RepositoryMapsSocketTimeoutToFriendlyVietnameseMessage() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = SocketTimeoutException("Read timed out")

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrders(page = 0, size = 10)

        assertTrue(result.isFailure)
        assertEquals(
            "Kết nối quá thời gian. Vui lòng thử lại.",
            result.exceptionOrNull()?.message
        )
    }
}
