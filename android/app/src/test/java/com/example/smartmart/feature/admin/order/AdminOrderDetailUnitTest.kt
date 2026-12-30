package com.example.smartmart.feature.admin.order

import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.feature.admin.order.data.AdminOrderApiService
import com.example.smartmart.feature.admin.order.data.AdminOrderRepository
import com.example.smartmart.feature.admin.order.presentation.AdminOrderViewModel
import com.example.smartmart.testutil.OrderTestFixtures
import java.io.IOException
import java.math.BigDecimal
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
 * Kiểm tra dữ liệu khách hàng, người nhận và các dòng sản phẩm của đơn (SWA-55).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminOrderDetailUnitTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var gateway: OrderTestFixtures.FakeAdminOrderGateway
    private lateinit var viewModel: AdminOrderViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        gateway = OrderTestFixtures.FakeAdminOrderGateway()
        viewModel = AdminOrderViewModel(gateway)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun tc01HttpContractGetAdminOrderDetailParsesCustomerRecipientAndItems() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.responseJson = """
            {
              "success": true,
              "message": "Lấy chi tiết đơn hàng thành công",
              "data": {
                "orderId": 201,
                "orderCode": "SM-DEMO-0002",
                "customerId": 4,
                "customerName": "Trần Hoàng Nam",
                "customerEmail": "khach2@smartmart.local",
                "customerPhone": "0900000004",
                "items": [
                  {
                    "productId": 4,
                    "productName": "Gạo 5kg",
                    "unitPrice": 95000.00,
                    "quantity": 1,
                    "lineTotal": 95000.00
                  }
                ],
                "shippingAddress": "45 Đường Lê Lợi, Phường Lê Lợi, Quy Nhơn, Gia Lai",
                "recipientName": "Trần Hoàng Nam",
                "recipientPhone": "0900000004",
                "voucherId": null,
                "discountAmount": 0.00,
                "subtotal": 95000.00,
                "shippingFee": 15000.00,
                "totalAmount": 110000.00,
                "orderStatus": "PENDING",
                "paymentStatus": "UNPAID",
                "paymentMethod": "EWALLET",
                "customerNote": "Giao trước 17h",
                "createdAt": "2026-12-16T10:15:00"
              }
            }
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrderDetail(201L)

        assertTrue(result.isSuccess)
        assertEquals("GET", server.lastRequest?.method)
        assertEquals("/api/admin/orders/201", server.lastRequest?.url?.encodedPath)

        val detail = result.getOrThrow()
        assertEquals("Trần Hoàng Nam", detail.customerName)
        assertEquals("khach2@smartmart.local", detail.customerEmail)
        assertEquals("45 Đường Lê Lợi, Phường Lê Lợi, Quy Nhơn, Gia Lai", detail.shippingAddress)
        assertEquals("EWALLET", detail.paymentMethod)
        assertEquals(0, BigDecimal("110000.00").compareTo(detail.totalAmount))
    }

    @Test
    fun tc02ViewModelLoadAdminOrderDetailEmitsLoadingThenSuccess() {
        viewModel.loadAdminOrderDetail(201L)
        assertTrue(viewModel.adminOrderDetailState.value is UiState.Loading)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.adminOrderDetailState.value as UiState.Success
        assertEquals(201L, state.data.orderId)
        assertEquals("SM-DEMO-0002", state.data.orderCode)
        assertEquals(1, gateway.detailCalls)
    }

    @Test
    fun tc03RepositoryGetAdminOrderDetailHandlesOrderNotFoundHttp404() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 404
        server.responseJson = """
            {"success":false,"message":"Đơn hàng không tồn tại","data":null}
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrderDetail(9999L)

        assertTrue(result.isFailure)
        assertEquals("Đơn hàng không tồn tại", result.exceptionOrNull()?.message)
    }

    @Test
    fun tc04ViewModelLoadAdminOrderDetailRejectsInvalidIdZeroOrNegative() {
        viewModel.loadAdminOrderDetail(0L)
        val state = viewModel.adminOrderDetailState.value
        assertTrue(state is UiState.Error)
        assertEquals("Mã đơn hàng không hợp lệ.", (state as UiState.Error).message)
        assertEquals(0, gateway.detailCalls)
    }

    @Test
    fun tc05RepositoryGetAdminOrderDetailRejectsNegativeIdWithoutNetworkCall() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))

        val result = repository.getAdminOrderDetail(-5L)

        assertTrue(result.isFailure)
        assertNull(server.lastRequest)
    }

    @Test
    fun tc06ViewModelLoadingNewOrderClearsPreviousActionFeedbackBanner() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.orderActionState.value is UiState.Success)

        // Mở đơn hàng khác -> thông báo xác nhận của đơn cũ phải về Idle
        viewModel.loadAdminOrderDetail(202L)
        assertTrue(viewModel.orderActionState.value is UiState.Idle)
    }

    @Test
    fun tc07DeserializationHandlesNullableCustomerPhoneVoucherAndNote() {
        val detail = OrderTestFixtures.sampleAdminDetail().copy(
            customerPhone = null,
            voucherId = null,
            customerNote = null
        )
        gateway.detailResult = Result.success(detail)

        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val loaded = (viewModel.adminOrderDetailState.value as UiState.Success).data
        assertNull(loaded.customerPhone)
        assertNull(loaded.voucherId)
        assertNull(loaded.customerNote)
    }

    @Test
    fun tc08RepositoryGetAdminOrderDetailMapsForbidden403ToPermissionMessage() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 403
        server.responseJson = """{}"""

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrderDetail(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Bạn không có quyền thực hiện thao tác này.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc09RepositoryGetAdminOrderDetailMasksServer500TechnicalDetails() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 500
        server.responseJson = """{"trace":"org.hibernate.LazyInitializationException"}"""

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrderDetail(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Máy chủ đang gặp sự cố. Vui lòng thử lại sau.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc10RepositoryGetAdminOrderDetailMapsNetworkIOException() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = IOException("Socket closed")

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrderDetail(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng.",
            result.exceptionOrNull()?.message
        )
    }
}
