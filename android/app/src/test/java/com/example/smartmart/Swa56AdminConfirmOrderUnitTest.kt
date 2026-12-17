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
 * Bộ Unit Test kiểm thử đầy đủ cho **User Story SWA-56 – Xác nhận đơn hàng** (Thành - Android Developer).
 *
 * Phạm vi kiểm thử:
 * 1. Hợp đồng HTTP `POST /api/admin/orders/{orderId}/confirm`.
 * 2. Luồng xác nhận thành công đơn `PENDING -> CONFIRMED`, cập nhật tức thì màn hình chi tiết và banner thông báo.
 * 3. Đồng bộ tự động sang danh sách đơn hàng quản trị (cả khi xem "Tất cả" và khi đang lọc "PENDING").
 * 4. Quy tắc nghiệp vụ: chỉ đơn `PENDING` mới được phép xác nhận; chặn xác nhận đơn đã `CONFIRMED`, `DELIVERED`, `CANCELLED`.
 * 5. Chống bấm đúp gửi trùng request khi đang xử lý (`Loading`) và giữ nguyên thông tin chi tiết nếu API báo lỗi.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Swa56AdminConfirmOrderUnitTest {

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
    fun tc01_httpContract_confirmOrder_sendsPostAndReturnsConfirmedDetail() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        val confirmedDto = Sprint3OrderTestFixtures.sampleAdminDetail(
            orderId = 201L,
            orderStatus = "CONFIRMED"
        )
        server.responseJson = Sprint3OrderTestFixtures.gson.toJson(
            com.example.smartmart.model.ApiResponse(
                success = true,
                message = "Đã xác nhận đơn hàng",
                data = confirmedDto
            )
        )

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.confirmOrder(201L)

        assertTrue(result.isSuccess)
        assertEquals("POST", server.lastRequest?.method)
        assertEquals("/api/admin/orders/201/confirm", server.lastRequest?.url?.encodedPath)
        assertEquals("CONFIRMED", result.getOrThrow().order.orderStatus)
        assertEquals("Đã xác nhận đơn hàng", result.getOrThrow().message)
    }

    @Test
    fun tc02_viewModel_confirmPendingOrder_updatesDetailToConfirmedAndEmitsMessage() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val detailState = viewModel.adminOrderDetailState.value as UiState.Success
        val actionState = viewModel.orderActionState.value as UiState.Success

        assertEquals("CONFIRMED", detailState.data.orderStatus)
        assertEquals("Đã xác nhận đơn hàng", actionState.data)
        assertEquals(1, gateway.confirmCalls)
    }

    @Test
    fun tc03_viewModel_confirmOrder_synchronizesStatusInAllOrdersList() {
        viewModel.loadAdminOrders(page = 0, status = null)
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val listPage = (viewModel.adminOrdersState.value as UiState.Success).data
        val updatedRow = listPage.content.first { it.orderId == 201L }
        assertEquals("CONFIRMED", updatedRow.orderStatus)
    }

    @Test
    fun tc04_viewModel_confirmOrder_removesOrderFromPendingFilteredList() {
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

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val listPage = (viewModel.adminOrdersState.value as UiState.Success).data
        assertTrue(listPage.content.none { it.orderId == 201L })
        assertEquals(0L, listPage.totalElements)
    }

    @Test
    fun tc05_businessRule_canAdminConfirm_onlyTrueForPending() {
        assertTrue(OrderFormatters.canAdminConfirm("PENDING"))
        assertTrue(OrderFormatters.canAdminConfirm(" pending "))
        assertFalse(OrderFormatters.canAdminConfirm("CONFIRMED"))
        assertFalse(OrderFormatters.canAdminConfirm("PREPARING"))
        assertFalse(OrderFormatters.canAdminConfirm("SHIPPING"))
        assertFalse(OrderFormatters.canAdminConfirm("DELIVERED"))
        assertFalse(OrderFormatters.canAdminConfirm("CANCELLED"))
        assertFalse(OrderFormatters.canAdminConfirm("REFUNDED"))
    }

    @Test
    fun tc06_viewModel_blocksConfirmWhenLoadedOrderIsAlreadyConfirmed() {
        gateway.detailResult = Result.success(
            Sprint3OrderTestFixtures.sampleAdminDetail(orderId = 201L, orderStatus = "CONFIRMED")
        )
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.confirmCalls)
        val actionState = viewModel.orderActionState.value as UiState.Error
        assertTrue(actionState.message.contains("PENDING"))
    }

    @Test
    fun tc07_viewModel_blocksConfirmWhenLoadedOrderIsCancelled() {
        gateway.detailResult = Result.success(
            Sprint3OrderTestFixtures.sampleAdminDetail(orderId = 201L, orderStatus = "CANCELLED")
        )
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.confirmCalls)
        assertTrue(viewModel.orderActionState.value is UiState.Error)
    }

    @Test
    fun tc08_viewModel_preventsDuplicateConfirmCallsWhileLoading() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmOrder(201L)
        assertTrue(viewModel.orderActionState.value is UiState.Loading)

        // Nhấn lần 2 liên tiếp khi đang Loading -> bị chặn
        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, gateway.confirmCalls)
    }

    @Test
    fun tc09_viewModel_confirmOrder_rejectsInvalidOrderId() {
        viewModel.confirmOrder(0L)

        val state = viewModel.orderActionState.value as UiState.Error
        assertEquals("Mã đơn hàng không hợp lệ.", state.message)
        assertEquals(0, gateway.confirmCalls)
    }

    @Test
    fun tc10_viewModel_confirmFailure_preservesLoadedOrderDetailOnScreen() {
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        gateway.confirmResult = Result.failure(
            IllegalStateException("Chỉ đơn hàng PENDING mới được xác nhận")
        )

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        // Chi tiết đơn vẫn còn nguyên trên màn hình, không bị mất
        assertTrue(viewModel.adminOrderDetailState.value is UiState.Success)
        val errorBanner = viewModel.orderActionState.value as UiState.Error
        assertEquals("Chỉ đơn hàng PENDING mới được xác nhận", errorBanner.message)
    }

    @Test
    fun tc11_repository_confirmOrder_mapsBackend400RuleRejection() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 400
        server.responseJson = """
            {"success":false,"message":"Chỉ đơn hàng PENDING mới được xác nhận","data":null}
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.confirmOrder(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Chỉ đơn hàng PENDING mới được xác nhận",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc12_repository_confirmOrder_mapsNetworkIOExceptionCleanly() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = IOException("Connection reset")

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.confirmOrder(201L)

        assertTrue(result.isFailure)
        assertEquals(
            "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng.",
            result.exceptionOrNull()?.message
        )
    }
}
