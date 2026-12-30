package com.example.smartmart.feature.admin.order

import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Kiểm tra danh sách đơn hàng và bộ lọc của quản trị viên (SWA-54).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminOrderListUnitTest {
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
    fun tc01HttpContractGetAdminOrdersCallsAdminEndpointWithQueryParams() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.responseJson = """
            {
              "success": true,
              "message": "Lấy danh sách đơn hàng thành công",
              "data": {
                "content": [
                  {
                    "orderId": 201,
                    "orderCode": "SM-DEMO-0002",
                    "customerId": 4,
                    "customerName": "Trần Hoàng Nam",
                    "customerEmail": "khach2@smartmart.local",
                    "orderStatus": "PENDING",
                    "paymentStatus": "UNPAID",
                    "subtotal": 145000.00,
                    "discountAmount": 0.00,
                    "shippingFee": 15000.00,
                    "totalAmount": 160000.00,
                    "createdAt": "2026-12-16T10:15:00"
                  }
                ],
                "currentPage": 0,
                "totalPages": 1,
                "totalElements": 1,
                "size": 10,
                "first": true,
                "last": true,
                "empty": false
              }
            }
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrders(page = 0, size = 10, status = "pending")

        assertTrue(result.isSuccess)
        val url = server.lastRequest!!.url
        assertEquals("GET", server.lastRequest!!.method)
        assertEquals("/api/admin/orders", url.encodedPath)
        assertEquals("0", url.queryParameter("page"))
        assertEquals("10", url.queryParameter("size"))
        assertEquals("PENDING", url.queryParameter("status"))
        assertEquals("Trần Hoàng Nam", result.getOrThrow().content.first().customerName)
    }

    @Test
    fun tc02ViewModelLoadAdminOrdersEmitsSuccessWithSystemOrders() {
        viewModel.loadAdminOrders(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.adminOrdersState.value
        assertTrue(state is UiState.Success)
        val data = (state as UiState.Success).data
        assertEquals(2, data.content.size)
        assertEquals(2L, data.totalElements)
    }

    @Test
    fun tc03StatusValidationAcceptsAll7ValidSqlServerStatuses() {
        OrderFormatters.VALID_ORDER_STATUSES.forEach { validStatus ->
            assertTrue(
                "Trạng thái $validStatus phải hợp lệ",
                OrderFormatters.isValidStatusFilter(validStatus)
            )
        }
        assertTrue(OrderFormatters.isValidStatusFilter(null))
    }

    @Test
    fun tc04ViewModelSelectStatusFilterRejectsUnsupportedStatusCode() {
        viewModel.selectStatusFilter("ARCHIVED")

        val state = viewModel.adminOrdersState.value
        assertTrue(state is UiState.Error)
        assertEquals("Trạng thái đơn hàng không hợp lệ.", (state as UiState.Error).message)
        assertEquals(0, gateway.listCalls)
    }

    @Test
    fun tc05QuickSearchFiltersByOrderCodeCaseInsensitively() {
        val sampleList = listOf(
            OrderTestFixtures.sampleAdminSummary(orderId = 1, orderCode = "SM-DEMO-0001"),
            OrderTestFixtures.sampleAdminSummary(orderId = 2, orderCode = "ORD-2026-999")
        )

        val matched = AdminOrderViewModel.filterOrdersByKeyword(sampleList, "ord-2026")
        assertEquals(1, matched.size)
        assertEquals("ORD-2026-999", matched.first().orderCode)
    }

    @Test
    fun tc06QuickSearchFiltersByCustomerNameAndEmail() {
        val sampleList = listOf(
            OrderTestFixtures.sampleAdminSummary(
                orderId = 1,
                customerName = "Nguyễn Minh Anh",
                customerEmail = "khach1@smartmart.local"
            ),
            OrderTestFixtures.sampleAdminSummary(
                orderId = 2,
                customerName = "Trần Hoàng Nam",
                customerEmail = "khach2@smartmart.local"
            )
        )

        val byName = AdminOrderViewModel.filterOrdersByKeyword(sampleList, "minh anh")
        assertEquals(1, byName.size)
        assertEquals(1L, byName.first().orderId)

        val byEmail = AdminOrderViewModel.filterOrdersByKeyword(sampleList, "KHACH2@")
        assertEquals(1, byEmail.size)
        assertEquals(2L, byEmail.first().orderId)
    }

    @Test
    fun tc07QuickSearchBlankKeywordReturnsOriginalListUnchanged() {
        val sampleList = listOf(
            OrderTestFixtures.sampleAdminSummary(orderId = 1),
            OrderTestFixtures.sampleAdminSummary(orderId = 2)
        )

        val result = AdminOrderViewModel.filterOrdersByKeyword(sampleList, "   ")
        assertEquals(2, result.size)
    }

    @Test
    fun tc08ViewModelPaginationNextAndPreviousRespectBoundaries() {
        gateway.listResult = Result.success(
            OrderPageDto(
                content = listOf(OrderTestFixtures.sampleAdminSummary()),
                currentPage = 0,
                totalPages = 2,
                totalElements = 11L,
                size = 10,
                first = true,
                last = false,
                empty = false
            )
        )
        viewModel.loadAdminOrders(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        // Ở trang 0 không được lùi về âm
        viewModel.previousPage()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, gateway.listCalls)

        // Chuyển sang trang 1 thành công
        viewModel.nextPage()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, gateway.listCalls)
        assertEquals(1, gateway.lastPage)
    }

    @Test
    fun tc09ViewModelHandlesEmptyAdminOrderList() {
        gateway.listResult = Result.success(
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

        viewModel.loadAdminOrders(page = 0)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.adminOrdersState.value as UiState.Success
        assertTrue(state.data.content.isEmpty())
    }

    @Test
    fun tc10RepositoryMapsHttp403ForbiddenForNonAdminAccount() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 403
        server.responseJson = """{}"""

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrders(page = 0, size = 10)

        assertTrue(result.isFailure)
        assertEquals(
            "Bạn không có quyền thực hiện thao tác này.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc11RepositoryMapsHttp401UnauthorizedCleanly() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 401
        server.responseJson = """
            {"success":false,"message":"Bạn cần đăng nhập để thực hiện chức năng này","data":null}
        """.trimIndent()

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrders(page = 0, size = 10)

        assertTrue(result.isFailure)
        assertEquals(
            "Bạn cần đăng nhập để thực hiện chức năng này",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc12RepositoryMapsIOExceptionToOfflineConnectionMessage() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = IOException("Network unreachable")

        val repository = AdminOrderRepository(server.retrofit.create(AdminOrderApiService::class.java))
        val result = repository.getAdminOrders(page = 0, size = 10)

        assertTrue(result.isFailure)
        assertEquals(
            "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng.",
            result.exceptionOrNull()?.message
        )
    }
}
