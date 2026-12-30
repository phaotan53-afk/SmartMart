package com.example.smartmart.feature.order

import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.feature.order.data.OrderApiService
import com.example.smartmart.feature.order.data.OrderRepository
import com.example.smartmart.feature.order.presentation.CustomerOrderViewModel
import com.example.smartmart.testutil.OrderTestFixtures
import java.io.IOException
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

/**
 * Kiểm tra lịch sử chuyển trạng thái và quyền truy cập đơn hàng (SWA-29).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OrderStatusUnitTest {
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
    fun tc01HttpContractGetOrderStatusCallsCorrectEndpointAndParsesHistory() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc02ViewModelLoadOrderStatusEmitsLoadingThenSuccess() {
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
    fun tc03ViewModelLoadOrderStatusHandlesEmptyHistoryGracefully() {
        gateway.statusResult = Result.success(
            OrderTestFixtures.sampleOrderStatus().copy(history = emptyList())
        )

        viewModel.loadOrderStatus(101L)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderStatusState.value as UiState.Success
        assertTrue(state.data.history.isEmpty())
    }

    @Test
    fun tc04ViewModelLoadOrderStatusRejectsInvalidZeroOrNegativeId() {
        viewModel.loadOrderStatus(0L)

        val state = viewModel.orderStatusState.value
        assertTrue(state is UiState.Error)
        assertEquals("Mã đơn hàng không hợp lệ.", (state as UiState.Error).message)
        assertEquals(0, gateway.statusCalls)
    }

    @Test
    fun tc05RepositoryGetOrderStatusRejectsNegativeOrderIdBeforeHttpCall() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))

        val result = repository.getCustomerOrderStatus(-10L)

        assertTrue(result.isFailure)
        assertEquals("Mã đơn hàng không hợp lệ.", result.exceptionOrNull()?.message)
        assertEquals(null, server.lastRequest)
    }

    @Test
    fun tc06RepositoryGetOrderStatusMapsUnauthorized401ToFriendlyMessage() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc07RepositoryGetOrderStatusBlocksAccessingAnotherUsersOrderHttp400() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc08RepositoryGetOrderStatusMapsNetworkDisconnectIOException() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc09RepositoryGetOrderStatusMasksInternalServerError500() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc10OrderFormattersTrackingStepIndexMapsAll5DeliveryStagesCorrectly() {
        assertEquals(0, OrderFormatters.getTrackingStepIndex("PENDING"))
        assertEquals(1, OrderFormatters.getTrackingStepIndex("CONFIRMED"))
        assertEquals(2, OrderFormatters.getTrackingStepIndex("PREPARING"))
        assertEquals(3, OrderFormatters.getTrackingStepIndex("SHIPPING"))
        assertEquals(4, OrderFormatters.getTrackingStepIndex("DELIVERED"))
    }

    @Test
    fun tc11OrderFormattersCancelledAndRefundedOrdersReturnTerminalFlag() {
        assertEquals(-1, OrderFormatters.getTrackingStepIndex("CANCELLED"))
        assertEquals(-1, OrderFormatters.getTrackingStepIndex("REFUNDED"))
        assertTrue(OrderFormatters.isCancelledOrRefunded("cancelled"))
        assertTrue(OrderFormatters.isCancelledOrRefunded("REFUNDED"))
        assertFalse(OrderFormatters.isCancelledOrRefunded("DELIVERED"))
    }

    @Test
    fun tc12OrderFormattersStatusLabelsAndDescriptionsAreClearVietnamese() {
        assertEquals("Chờ xác nhận", OrderFormatters.getOrderStatusLabel("PENDING"))
        assertEquals("Đang giao hàng", OrderFormatters.getOrderStatusLabel("SHIPPING"))
        assertEquals("Đã giao thành công", OrderFormatters.getOrderStatusLabel("DELIVERED"))
        assertTrue(OrderFormatters.getOrderStatusDescription("CANCELLED").contains("hoàn trả"))
    }
}
