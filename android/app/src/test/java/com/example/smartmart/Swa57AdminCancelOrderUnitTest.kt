package com.example.smartmart

import androidx.lifecycle.viewModelScope
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.repository.AdminOrderRepository
import com.example.smartmart.service.order.AdminOrderApiService
import com.example.smartmart.utils.OrderFormatters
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Bộ Unit Test kiểm thử đầy đủ cho **User Story SWA-57 – Hủy đơn hàng & hoàn kho** (Thành - Android Developer).
 *
 * Phạm vi kiểm thử:
 * 1. Hợp đồng HTTP `POST /api/admin/orders/{orderId}/cancel`.
 * 2. Luồng hủy đơn `PENDING -> CANCELLED` thành công, nhận thông báo `"Đã hủy đơn hàng và hoàn kho"`.
 * 3. Đồng bộ tự động sang danh sách đơn hàng bên ngoài (cập nhật sang `CANCELLED` hoặc gỡ khỏi bộ lọc `PENDING`).
 * 4. Quy tắc nghiệp vụ: chặn hủy đơn khi trạng thái không phải `PENDING` (ví dụ đã giao hoặc đã hủy trước đó).
 * 5. Chống bấm đúp gửi 2 lần hoàn kho, xử lý lỗi HTTP 400 / 404 / 500 / `IOException` và ẩn thông báo `clearActionMessage`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Swa57AdminCancelOrderUnitTest {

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
    fun tc01_httpContract_cancelOrder_sendsPostAndReturnsCancelledDetail() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        val cancelledDto = Sprint3OrderTestFixtures.sampleAdminDetail(
            orderId = 201L,
            orderStatus = "CANCELLED"
        )
        server.responseJson = Sprint3OrderTestFixtures.gson.toJson(
            com.example.smartmart.model.ApiResponse(
                success = true,
                message = "Đã hủy đơn hàng và hoàn kho",
                data = cancelledDto
            )
        )

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.cancelOrder(201L)

        assertTrue(result.isSuccess)
        assertEquals("POST", server.lastRequest?.method)
        assertEquals("/api/admin/orders/201/cancel", server.lastRequest?.url?.encodedPath)
        assertEquals("CANCELLED", result.getOrThrow().order.orderStatus)
        assertEquals("Đã hủy đơn hàng và hoàn kho", result.getOrThrow().message)
    }

    @Test
    fun tc02_viewModel_cancelPendingOrder_updatesDetailToCancelledAndShowsRestockMessage() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val detailState = viewModel.adminOrderDetailState.value as UiState.Success
        val actionState = viewModel.orderActionState.value as UiState.Success

        assertEquals("CANCELLED", detailState.data.orderStatus)
        assertEquals("Đã hủy đơn hàng và hoàn kho", actionState.data)
        assertEquals(1, gateway.cancelCalls)
    }

    @Test
    fun tc03_viewModel_cancelOrder_synchronizesCancelledStatusInAllOrdersList() {
        viewModel.loadAdminOrders(page = 0, status = null)
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val listPage = (viewModel.adminOrdersState.value as UiState.Success).data
        val updatedRow = listPage.content.first { it.orderId == 201L }
        assertEquals("CANCELLED", updatedRow.orderStatus)
    }

    @Test
    fun tc04_viewModel_cancelOrder_removesOrderFromPendingFilteredPage() {
        gateway.listResult = Result.success(
            OrderPageDto(
                content = listOf(
                    Sprint3OrderTestFixtures.sampleAdminSummary(orderId = 201L, orderStatus = "PENDING")
                ),
                currentPage = 0,
                totalPages = 1,
                totalElements = 1L,
                size = 10,
                first = true,
                last = true,
                empty = false
            )
        )
        viewModel.selectStatusFilter("PENDING")
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val listPage = (viewModel.adminOrdersState.value as UiState.Success).data
        assertTrue(listPage.content.isEmpty())
        assertEquals(0L, listPage.totalElements)
    }

    @Test
    fun tc05_businessRule_canAdminCancel_onlyTrueForPendingOrders() {
        assertTrue(OrderFormatters.canAdminCancel("PENDING"))
        assertFalse(OrderFormatters.canAdminCancel("CONFIRMED"))
        assertFalse(OrderFormatters.canAdminCancel("PREPARING"))
        assertFalse(OrderFormatters.canAdminCancel("SHIPPING"))
        assertFalse(OrderFormatters.canAdminCancel("DELIVERED"))
        assertFalse(OrderFormatters.canAdminCancel("CANCELLED"))
        assertFalse(OrderFormatters.canAdminCancel("REFUNDED"))
    }

    @Test
    fun tc06_viewModel_blocksCancelWhenOrderAlreadyDeliveredOrCancelled() {
        gateway.detailResult = Result.success(
            Sprint3OrderTestFixtures.sampleAdminDetail(orderId = 201L, orderStatus = "DELIVERED")
        )
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.cancelCalls)
        val err = viewModel.orderActionState.value as UiState.Error
        assertTrue(err.message.contains("PENDING"))
    }

    @Test
    fun tc07_viewModel_preventsDuplicateCancelCallsToAvoidDoubleRestockRequest() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder(201L)
        assertTrue(viewModel.orderActionState.value is UiState.Loading)

        // Nhấn hủy lặp lại khi request đầu chưa xong -> chặn tuyệt đối
        viewModel.cancelOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.cancelCalls)
    }

    @Test
    fun tc08_viewModel_cancelOrder_rejectsZeroOrNegativeId() {
        viewModel.cancelOrder(-1L)

        val err = viewModel.orderActionState.value as UiState.Error
        assertEquals("Mã đơn hàng không hợp lệ.", err.message)
        assertEquals(0, gateway.cancelCalls)
    }

    @Test
    fun tc09_repository_cancelOrder_mapsBackend400RuleRejection() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 400
        server.responseJson = """
            {"success":false,"message":"Chỉ đơn hàng PENDING mới được hủy và hoàn kho","data":null}
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.cancelOrder(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Chỉ đơn hàng PENDING mới được hủy và hoàn kho",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc10_repository_cancelOrder_mapsHttp404OrderNotFound() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 404
        server.responseJson = """
            {"success":false,"message":"Đơn hàng không tồn tại","data":null}
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.cancelOrder(999L)

        assertTrue(result.isFailure)
        assertEquals("Đơn hàng không tồn tại", result.exceptionOrNull()?.message)
    }

    @Test
    fun tc11_repository_cancelOrder_mapsNetworkIOException() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = IOException("Offline")

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.cancelOrder(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc12_viewModel_clearActionMessage_hidesBannerWithoutClearingDetail() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cancelOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.orderActionState.value is UiState.Success)

        viewModel.clearActionMessage()

        assertTrue(viewModel.orderActionState.value is UiState.Idle)
        assertTrue(viewModel.adminOrderDetailState.value is UiState.Success)
    }
}
