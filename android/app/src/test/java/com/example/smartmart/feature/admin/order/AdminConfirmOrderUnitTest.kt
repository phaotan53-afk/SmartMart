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
 * Kiểm tra xác nhận đơn và cập nhật dữ liệu sau khi xác nhận (SWA-56).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminConfirmOrderUnitTest {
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
    fun tc01HttpContractConfirmOrderSendsPostAndReturnsConfirmedDetail() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        val confirmedDto = OrderTestFixtures.sampleAdminDetail(
            orderId = 201L,
            orderStatus = "CONFIRMED"
        )
        server.responseJson = OrderTestFixtures.gson.toJson(
            ApiResponse(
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
    fun tc02ViewModelConfirmPendingOrderUpdatesDetailToConfirmedAndEmitsMessage() {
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
    fun tc03ViewModelConfirmOrderSynchronizesStatusInAllOrdersList() {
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
    fun tc04ViewModelConfirmOrderRemovesOrderFromPendingFilteredList() {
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

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        val listPage = (viewModel.adminOrdersState.value as UiState.Success).data
        assertTrue(listPage.content.none { it.orderId == 201L })
        assertEquals(0L, listPage.totalElements)
    }

    @Test
    fun tc05BusinessRuleCanAdminConfirmOnlyTrueForPending() {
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
    fun tc06ViewModelBlocksConfirmWhenLoadedOrderIsAlreadyConfirmed() {
        gateway.detailResult = Result.success(
            OrderTestFixtures.sampleAdminDetail(orderId = 201L, orderStatus = "CONFIRMED")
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
    fun tc07ViewModelBlocksConfirmWhenLoadedOrderIsCancelled() {
        gateway.detailResult = Result.success(
            OrderTestFixtures.sampleAdminDetail(orderId = 201L, orderStatus = "CANCELLED")
        )
        viewModel.loadAdminOrderDetail(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmOrder(201L)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, gateway.confirmCalls)
        assertTrue(viewModel.orderActionState.value is UiState.Error)
    }

    @Test
    fun tc08ViewModelPreventsDuplicateConfirmCallsWhileLoading() {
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
    fun tc09ViewModelConfirmOrderRejectsInvalidOrderId() {
        viewModel.confirmOrder(0L)

        val state = viewModel.orderActionState.value as UiState.Error
        assertEquals("Mã đơn hàng không hợp lệ.", state.message)
        assertEquals(0, gateway.confirmCalls)
    }

    @Test
    fun tc10ViewModelConfirmFailurePreservesLoadedOrderDetailOnScreen() {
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
    fun tc11RepositoryConfirmOrderMapsBackend400RuleRejection() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc12RepositoryConfirmOrderMapsNetworkIOExceptionCleanly() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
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
