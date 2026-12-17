package com.example.smartmart

import androidx.lifecycle.viewModelScope
import com.example.smartmart.repository.OrderRepository
import com.example.smartmart.service.order.OrderApiService
import com.example.smartmart.utils.OrderFormatters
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Bộ Unit Test kiểm thử đầy đủ cho **User Story SWA-29 – Xem trạng thái đơn hàng** (Thành - Android Developer).
 *
 * Phạm vi kiểm thử:
 * 1. Hợp đồng HTTP `GET /api/orders/{orderId}/status` và giải mã JSON lịch sử trạng thái.
 * 2. Luồng ViewModel tải trạng thái thành công (`Loading -> Success`).
 * 3. Xử lý danh sách lịch sử trạng thái rỗng.
 * 4. Kiểm tra đầu vào `orderId <= 0` tại ViewModel & Repository.
 * 5. Xử lý lỗi phân quyền (HTTP 401, HTTP 400 đơn của người khác), lỗi máy chủ (HTTP 500) và mất mạng (`IOException`).
 * 6. Kiểm tra thuật toán ánh xạ bước tiến trình giao hàng (Stepper 5 bước & trạng thái Hủy/Hoàn tiền).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Swa29OrderStatusUnitTest {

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
    fun tc01_httpContract_getOrderStatus_callsCorrectEndpointAndParsesHistory() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.responseJson = """
            {
              "success": true,
              "message": "Lấy trạng thái đơn hàng thành công",
              "data": {
                "orderId": 101,
                "orderCode": "SM-DEMO-0001",
                "orderStatus": "SHIPPING",
                "paymentStatus": "UNPAID",
                "history": [
                  {
                    "oldStatus": null,
                    "newStatus": "PENDING",
                    "note": "Khởi tạo đơn hàng mới",
                    "changedAt": "2026-12-16T08:00:00"
                  },
                  {
                    "oldStatus": "PENDING",
                    "newStatus": "CONFIRMED",
                    "note": "Quản trị viên xác nhận",
                    "changedAt": "2026-12-16T08:30:00"
                  }
                ]
              }
            }
        """.trimIndent()

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderStatus(101L)

        assertTrue(result.isSuccess)
        assertEquals("GET", server.lastRequest?.method)
        assertEquals("/api/orders/101/status", server.lastRequest?.url?.encodedPath)

        val dto = result.getOrThrow()
        assertEquals("SM-DEMO-0001", dto.orderCode)
        assertEquals("SHIPPING", dto.orderStatus)
        assertEquals(2, dto.history.size)
        assertEquals("CONFIRMED", dto.history[1].newStatus)
    }

    @Test
    fun tc02_viewModel_loadOrderStatus_emitsLoadingThenSuccess() {
        viewModel.loadOrderStatus(101L)
        assertTrue(viewModel.orderStatusState.value is UiState.Loading)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderStatusState.value
        assertTrue(state is UiState.Success)
        val data = (state as UiState.Success).data
        assertEquals(101L, data.orderId)
        assertEquals("CONFIRMED", data.orderStatus)
        assertEquals(1, gateway.statusCalls)
    }

    @Test
    fun tc03_viewModel_loadOrderStatus_handlesEmptyHistoryGracefully() {
        gateway.statusResult = Result.success(
            Sprint3OrderTestFixtures.sampleOrderStatus().copy(history = emptyList())
        )

        viewModel.loadOrderStatus(101L)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderStatusState.value as UiState.Success
        assertTrue(state.data.history.isEmpty())
    }

    @Test
    fun tc04_viewModel_loadOrderStatus_rejectsInvalidZeroOrNegativeId() {
        viewModel.loadOrderStatus(0L)

        val state = viewModel.orderStatusState.value
        assertTrue(state is UiState.Error)
        assertEquals("Mã đơn hàng không hợp lệ.", (state as UiState.Error).message)
        assertEquals(0, gateway.statusCalls)
    }

    @Test
    fun tc05_repository_getOrderStatus_rejectsNegativeOrderIdBeforeHttpCall() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))

        val result = repository.getCustomerOrderStatus(-10L)

        assertTrue(result.isFailure)
        assertEquals("Mã đơn hàng không hợp lệ.", result.exceptionOrNull()?.message)
        assertEquals(null, server.lastRequest)
    }

    @Test
    fun tc06_repository_getOrderStatus_mapsUnauthorized401ToFriendlyMessage() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 401
        server.responseJson = """
            {"success":false,"message":"Bạn cần đăng nhập để thực hiện chức năng này","data":null}
        """.trimIndent()

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderStatus(101L)

        assertTrue(result.isFailure)
        assertEquals(
            "Bạn cần đăng nhập để thực hiện chức năng này",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc07_repository_getOrderStatus_blocksAccessingAnotherUsersOrderHttp400() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 400
        server.responseJson = """
            {"success":false,"message":"Đơn hàng không tồn tại hoặc không thuộc về bạn","data":null}
        """.trimIndent()

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderStatus(999L)

        assertTrue(result.isFailure)
        assertEquals(
            "Đơn hàng không tồn tại hoặc không thuộc về bạn",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc08_repository_getOrderStatus_mapsNetworkDisconnectIOException() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = IOException("Connection refused")

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderStatus(101L)

        assertTrue(result.isFailure)
        assertEquals(
            "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc09_repository_getOrderStatus_masksInternalServerError500() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 500
        server.responseJson = """{"error":"NullPointerException at SQLDriver.line:42"}"""

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderStatus(101L)

        assertTrue(result.isFailure)
        val msg = result.exceptionOrNull()?.message.orEmpty()
        assertEquals("Máy chủ đang gặp sự cố. Vui lòng thử lại sau.", msg)
        assertFalse(msg.contains("NullPointerException"))
    }

    @Test
    fun tc10_orderFormatters_trackingStepIndex_mapsAll5DeliveryStagesCorrectly() {
        assertEquals(0, OrderFormatters.getTrackingStepIndex("PENDING"))
        assertEquals(1, OrderFormatters.getTrackingStepIndex("CONFIRMED"))
        assertEquals(2, OrderFormatters.getTrackingStepIndex("PREPARING"))
        assertEquals(3, OrderFormatters.getTrackingStepIndex("SHIPPING"))
        assertEquals(4, OrderFormatters.getTrackingStepIndex("DELIVERED"))
    }

    @Test
    fun tc11_orderFormatters_cancelledAndRefundedOrders_returnTerminalFlag() {
        assertEquals(-1, OrderFormatters.getTrackingStepIndex("CANCELLED"))
        assertEquals(-1, OrderFormatters.getTrackingStepIndex("REFUNDED"))
        assertTrue(OrderFormatters.isCancelledOrRefunded("cancelled"))
        assertTrue(OrderFormatters.isCancelledOrRefunded("REFUNDED"))
        assertFalse(OrderFormatters.isCancelledOrRefunded("DELIVERED"))
    }

    @Test
    fun tc12_orderFormatters_statusLabelsAndDescriptions_areClearVietnamese() {
        assertEquals("Chờ xác nhận", OrderFormatters.getOrderStatusLabel("PENDING"))
        assertEquals("Đang giao hàng", OrderFormatters.getOrderStatusLabel("SHIPPING"))
        assertEquals("Đã giao thành công", OrderFormatters.getOrderStatusLabel("DELIVERED"))
        assertTrue(OrderFormatters.getOrderStatusDescription("CANCELLED").contains("hoàn trả"))
    }
}
