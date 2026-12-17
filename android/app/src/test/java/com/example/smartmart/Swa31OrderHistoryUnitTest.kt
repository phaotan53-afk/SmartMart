package com.example.smartmart

import androidx.lifecycle.viewModelScope
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.repository.OrderRepository
import com.example.smartmart.service.order.OrderApiService
import com.example.smartmart.utils.UiState
import com.example.smartmart.viewmodel.CustomerOrderViewModel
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
import java.net.SocketTimeoutException

/**
 * Bộ Unit Test kiểm thử đầy đủ cho **User Story SWA-31 – Xem lịch sử mua hàng** (Thành - Android Developer).
 *
 * Phạm vi kiểm thử:
 * 1. Hợp đồng HTTP `GET /api/orders?page=&size=&status=` và giải mã cấu trúc phân trang `OrderPageDto`.
 * 2. Tải danh sách lịch sử mua hàng thành công (`UiState.Success`).
 * 3. Xử lý danh sách rỗng khi tài khoản khách chưa có đơn hàng nào.
 * 4. Lọc theo trạng thái (`selectStatusFilter`) tự động đưa trang về 0 và chuẩn hóa chữ hoa/khoảng trắng.
 * 5. Chuyển trang `nextPage()` và `previousPage()` an toàn ở biên trang đầu / trang cuối.
 * 6. Chặn tham số phân trang hoặc trạng thái lọc không hợp lệ và xử lý timeout mạng.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Swa31OrderHistoryUnitTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var gateway: Sprint3OrderTestFixtures.FakeCustomerOrderGateway
    private lateinit var viewModel: CustomerOrderViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        gateway = Sprint3OrderTestFixtures.FakeCustomerOrderGateway()
        viewModel = CustomerOrderViewModel(gateway)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun tc01_httpContract_getCustomerOrders_sendsCorrectQueryParameters() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc02_viewModel_loadOrderHistory_emitsSuccessWithOrders() {
        viewModel.loadOrderHistory(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderHistoryState.value
        assertTrue(state is UiState.Success)
        val page = (state as UiState.Success).data
        assertEquals(1, page.content.size)
        assertEquals("SM-DEMO-0001", page.content[0].orderCode)
    }

    @Test
    fun tc03_viewModel_loadOrderHistory_handlesEmptyOrderList() {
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
    fun tc04_viewModel_selectStatusFilter_resetsPageToZeroAndNormalizesFilter() {
        viewModel.selectStatusFilter("  shipping ")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.lastRequestedPage)
        assertEquals("SHIPPING", gateway.lastRequestedStatus)
        assertEquals("SHIPPING", viewModel.selectedStatusFilter.value)
    }

    @Test
    fun tc05_viewModel_selectAllFilter_passesNullStatusToBackend() {
        viewModel.selectStatusFilter("PENDING")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectStatusFilter(null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(gateway.lastRequestedStatus)
        assertNull(viewModel.selectedStatusFilter.value)
    }

    @Test
    fun tc06_viewModel_nextPage_advancesWhenMorePagesExist() {
        gateway.historyResult = Result.success(
            OrderPageDto(
                content = listOf(Sprint3OrderTestFixtures.sampleCustomerOrder()),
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
                content = listOf(Sprint3OrderTestFixtures.sampleCustomerOrder(orderId = 102L)),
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
    fun tc07_viewModel_nextPage_doesNotCallApiWhenAlreadyAtLastPage() {
        viewModel.loadOrderHistory(page = 0) // totalPages = 1, last = true
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, gateway.historyCalls)

        viewModel.nextPage()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.historyCalls)
    }

    @Test
    fun tc08_viewModel_previousPage_goesBackWhenNotFirstPage() {
        gateway.historyResult = Result.success(
            OrderPageDto(
                content = listOf(Sprint3OrderTestFixtures.sampleCustomerOrder()),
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
    fun tc09_viewModel_previousPage_doesNotCallApiAtPageZero() {
        viewModel.loadOrderHistory(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, gateway.historyCalls)

        viewModel.previousPage()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.historyCalls)
    }

    @Test
    fun tc10_viewModel_rejectsNegativePageAndInvalidStatus() {
        viewModel.loadOrderHistory(page = -1)
        assertTrue(viewModel.orderHistoryState.value is UiState.Error)
        assertEquals(0, gateway.historyCalls)

        viewModel.loadOrderHistory(page = 0, status = "INVALID_STATUS")
        val state = viewModel.orderHistoryState.value as UiState.Error
        assertEquals("Bộ lọc trạng thái không hợp lệ.", state.message)
        assertEquals(0, gateway.historyCalls)
    }

    @Test
    fun tc11_repository_rejectsInvalidPageSizeBounds() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))

        val zeroSize = repository.getCustomerOrders(page = 0, size = 0)
        val overSize = repository.getCustomerOrders(page = 0, size = 101)

        assertTrue(zeroSize.isFailure)
        assertTrue(overSize.isFailure)
        assertNull(server.lastRequest)
    }

    @Test
    fun tc12_repository_mapsSocketTimeoutToFriendlyVietnameseMessage() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
