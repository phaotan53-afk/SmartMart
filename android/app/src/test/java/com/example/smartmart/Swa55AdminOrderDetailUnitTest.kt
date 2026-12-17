package com.example.smartmart

import androidx.lifecycle.viewModelScope
import com.example.smartmart.repository.AdminOrderRepository
import com.example.smartmart.service.order.AdminOrderApiService
import com.example.smartmart.utils.UiState
import com.example.smartmart.viewmodel.AdminOrderViewModel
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
import java.io.IOException
import java.math.BigDecimal

/**
 * Bộ Unit Test kiểm thử đầy đủ cho **User Story SWA-55 – Xem chi tiết đơn hàng cần xử lý** (Thành - Android Developer).
 *
 * Phạm vi kiểm thử:
 * 1. Hợp đồng HTTP `GET /api/admin/orders/{orderId}` và giải mã đầy đủ thông tin khách hàng, người nhận,
 *    địa chỉ, sản phẩm, voucher và giá trị thanh toán (`AdminOrderDetailDto`).
 * 2. Luồng ViewModel tải chi tiết đơn hàng thành công (`Loading -> Success`).
 * 3. Xử lý trường hợp đơn hàng không tồn tại (HTTP 404 từ `ResourceNotFoundException` của Nhân).
 * 4. Chặn `orderId <= 0`, làm sạch banner thao tác cũ khi mở đơn mới, xử lý trường dữ liệu tùy chọn `null`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Swa55AdminOrderDetailUnitTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var gateway: Sprint3OrderTestFixtures.FakeAdminOrderGateway
    private lateinit var viewModel: AdminOrderViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        gateway = Sprint3OrderTestFixtures.FakeAdminOrderGateway()
        viewModel = AdminOrderViewModel(gateway)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun tc01_httpContract_getAdminOrderDetail_parsesCustomerRecipientAndItems() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc02_viewModel_loadAdminOrderDetail_emitsLoadingThenSuccess() {
        viewModel.loadAdminOrderDetail(201L)
        assertTrue(viewModel.adminOrderDetailState.value is UiState.Loading)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.adminOrderDetailState.value as UiState.Success
        assertEquals(201L, state.data.orderId)
        assertEquals("SM-DEMO-0002", state.data.orderCode)
        assertEquals(1, gateway.detailCalls)
    }

    @Test
    fun tc03_repository_getAdminOrderDetail_handlesOrderNotFoundHttp404() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc04_viewModel_loadAdminOrderDetail_rejectsInvalidIdZeroOrNegative() {
        viewModel.loadAdminOrderDetail(0L)
        val state = viewModel.adminOrderDetailState.value
        assertTrue(state is UiState.Error)
        assertEquals("Mã đơn hàng không hợp lệ.", (state as UiState.Error).message)
        assertEquals(0, gateway.detailCalls)
    }

    @Test
    fun tc05_repository_getAdminOrderDetail_rejectsNegativeIdWithoutNetworkCall() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))

        val result = repository.getAdminOrderDetail(-5L)

        assertTrue(result.isFailure)
        assertNull(server.lastRequest)
    }

    @Test
    fun tc06_viewModel_loadingNewOrder_clearsPreviousActionFeedbackBanner() {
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
    fun tc07_deserialization_handlesNullableCustomerPhoneVoucherAndNote() {
        val detail = Sprint3OrderTestFixtures.sampleAdminDetail().copy(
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
    fun tc08_repository_getAdminOrderDetail_mapsForbidden403ToPermissionMessage() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc09_repository_getAdminOrderDetail_masksServer500TechnicalDetails() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc10_repository_getAdminOrderDetail_mapsNetworkIOException() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
