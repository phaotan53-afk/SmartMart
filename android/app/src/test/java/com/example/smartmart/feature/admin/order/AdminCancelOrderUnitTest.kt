package com.example.smartmart.feature.admin.order

import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.admin.order.data.AdminOrderApiService
import com.example.smartmart.feature.admin.order.data.AdminOrderRepository
import com.example.smartmart.feature.admin.order.presentation.AdminOrderViewModel
import com.example.smartmart.feature.order.domain.OrderPageDto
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
 * Kiểm tra yêu cầu hủy đơn và thông báo hoàn kho (SWA-57).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminCancelOrderUnitTest {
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
    fun tc01HttpContractCancelOrderSendsPostAndReturnsCancelledDetail() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        val cancelledDto = OrderTestFixtures.sampleAdminDetail(
            orderId = 201L,
            orderStatus = "CANCELLED"
        )
        server.responseJson = OrderTestFixtures.gson.toJson(
            ApiResponse(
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
    fun tc02ViewModelCancelPendingOrderUpdatesDetailToCancelledAndShowsRestockMessage() {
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
    fun tc03ViewModelCancelOrderSynchronizesCancelledStatusInAllOrdersList() {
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
    fun tc04ViewModelCancelOrderRemovesOrderFromPendingFilteredPage() {
        gateway.listResult = Result.success(
            OrderPageDto(
                content = listOf(
                    OrderTestFixtures.sampleAdminSummary(orderId = 201L, orderStatus = "PENDING")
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
    fun tc05BusinessRuleCanAdminCancelOnlyTrueForPendingOrders() {
        assertTrue(OrderFormatters.canAdminCancel("PENDING"))
        assertFalse(OrderFormatters.canAdminCancel("CONFIRMED"))
        assertFalse(OrderFormatters.canAdminCancel("PREPARING"))
        assertFalse(OrderFormatters.canAdminCancel("SHIPPING"))
        assertFalse(OrderFormatters.canAdminCancel("DELIVERED"))
        assertFalse(OrderFormatters.canAdminCancel("CANCELLED"))
        assertFalse(OrderFormatters.canAdminCancel("REFUNDED"))
    }

    @Test
    fun tc06ViewModelBlocksCancelWhenOrderAlreadyDeliveredOrCancelled() {
        gateway.detailResult = Result.success(
            OrderTestFixtures.sampleAdminDetail(orderId = 201L, orderStatus = "DELIVERED")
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
    fun tc07ViewModelPreventsDuplicateCancelCallsToAvoidDoubleRestockRequest() {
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
    fun tc08ViewModelCancelOrderRejectsZeroOrNegativeId() {
        viewModel.cancelOrder(-1L)

        val err = viewModel.orderActionState.value as UiState.Error
        assertEquals("Mã đơn hàng không hợp lệ.", err.message)
        assertEquals(0, gateway.cancelCalls)
    }

    @Test
    fun tc09RepositoryCancelOrderMapsBackend400RuleRejection() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc10RepositoryCancelOrderMapsHttp404OrderNotFound() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc11RepositoryCancelOrderMapsNetworkIOException() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc12ViewModelClearActionMessageHidesBannerWithoutClearingDetail() {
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
