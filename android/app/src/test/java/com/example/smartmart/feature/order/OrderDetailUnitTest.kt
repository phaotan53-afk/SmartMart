package com.example.smartmart.feature.order

import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.feature.order.data.OrderApiService
import com.example.smartmart.feature.order.data.OrderRepository
import com.example.smartmart.feature.order.presentation.CustomerOrderViewModel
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
 * Kiểm tra dữ liệu chi tiết đơn đã mua và các lỗi truy vấn (SWA-32).
 *
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OrderDetailUnitTest {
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
    fun tc01HttpContractGetCustomerOrderDetailParsesProductsAndMoneyAccurately() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.responseJson = """
            {
              "success": true,
              "message": "Lấy chi tiết đơn hàng thành công",
              "data": {
                "orderId": 101,
                "orderCode": "SM-DEMO-0001",
                "orderStatus": "DELIVERED",
                "paymentStatus": "PAID",
                "paymentMethod": "COD",
                "subtotal": 69000.00,
                "discountAmount": 6900.00,
                "shippingFee": 15000.00,
                "totalAmount": 77100.00,
                "shippingAddress": "123 Đường Nguyễn Huệ, Phường Trần Phú, Quy Nhơn, Gia Lai",
                "customerNote": "Giao buổi sáng",
                "createdAt": "2026-12-16T08:30:00",
                "items": [
                  {
                    "productId": 2,
                    "productName": "Sữa tươi 1 lít",
                    "unitPrice": 32000.00,
                    "quantity": 2,
                    "lineTotal": 64000.00
                  },
                  {
                    "productId": 1,
                    "productName": "Nước suối 500ml",
                    "unitPrice": 5000.00,
                    "quantity": 1,
                    "lineTotal": 5000.00
                  }
                ]
              }
            }
        """.trimIndent()

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderDetail(101L)

        assertTrue(result.isSuccess)
        assertEquals("GET", server.lastRequest?.method)
        assertEquals("/api/orders/101", server.lastRequest?.url?.encodedPath)

        val order = result.getOrThrow()
        assertEquals("SM-DEMO-0001", order.orderCode)
        assertEquals(2, order.items.size)
        assertEquals(0, BigDecimal("64000.00").compareTo(order.items[0].lineTotal))
        assertEquals(0, BigDecimal("6900.00").compareTo(order.discountAmount))
        assertEquals(0, BigDecimal("77100.00").compareTo(order.totalAmount))
    }

    @Test
    fun tc02ViewModelLoadOrderDetailEmitsSuccessWithFullItems() {
        viewModel.loadOrderDetail(101L)
        assertTrue(viewModel.orderDetailState.value is UiState.Loading)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderDetailState.value as UiState.Success
        assertEquals("SM-DEMO-0001", state.data.orderCode)
        assertEquals(3, state.data.items.sumOf { it.quantity })
        assertEquals(1, gateway.detailCalls)
    }

    @Test
    fun tc03ViewModelLoadOrderDetailHandlesNullCustomerNoteAndZeroDiscount() {
        gateway.detailResult = Result.success(
            OrderTestFixtures.sampleCustomerOrder(
                discountAmount = BigDecimal.ZERO,
                customerNote = null
            )
        )

        viewModel.loadOrderDetail(101L)
        testDispatcher.scheduler.advanceUntilIdle()

        val order = (viewModel.orderDetailState.value as UiState.Success).data
        assertNull(order.customerNote)
        assertEquals(0, BigDecimal.ZERO.compareTo(order.discountAmount))
        assertEquals(0, BigDecimal("84000.00").compareTo(order.totalAmount))
    }

    @Test
    fun tc04ViewModelLoadOrderDetailRejectsZeroAndNegativeOrderId() {
        viewModel.loadOrderDetail(0L)
        assertEquals(
            "Mã đơn hàng không hợp lệ.",
            (viewModel.orderDetailState.value as UiState.Error).message
        )

        viewModel.loadOrderDetail(-99L)
        assertEquals(
            "Mã đơn hàng không hợp lệ.",
            (viewModel.orderDetailState.value as UiState.Error).message
        )
        assertEquals(0, gateway.detailCalls)
    }

    @Test
    fun tc05RepositoryGetOrderDetailRejectsUnauthorizedAccessToOtherCustomerOrder() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 400
        server.responseJson = """
            {"success":false,"message":"Đơn hàng không tồn tại hoặc không thuộc về bạn","data":null}
        """.trimIndent()

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderDetail(555L)

        assertTrue(result.isFailure)
        assertEquals(
            "Đơn hàng không tồn tại hoặc không thuộc về bạn",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc06RepositoryGetOrderDetailMapsHttp404ToNotFoundMessage() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 404
        server.responseJson = """{}"""

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderDetail(404L)

        assertTrue(result.isFailure)
        assertEquals("Không tìm thấy dữ liệu.", result.exceptionOrNull()?.message)
    }

    @Test
    fun tc07RepositoryGetOrderDetailMapsNetworkIOExceptionCleanly() = runBlocking {
        val server = OrderTestFixtures.OfflineOrderHttpServer()
        server.networkFailure = IOException("No route to host")

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderDetail(101L)

        assertTrue(result.isFailure)
        assertEquals(
            "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun tc08ViewModelResetDetailStateReturnsToIdle() {
        viewModel.loadOrderDetail(101L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.orderDetailState.value is UiState.Success)

        viewModel.resetDetailState()
        assertTrue(viewModel.orderDetailState.value is UiState.Idle)
    }

    @Test
    fun tc09OrderFormattersFormatCurrencyFormatsVietnameseDongProperly() {
        assertEquals("0 đ", OrderFormatters.formatCurrency(null))
        assertEquals("0 đ", OrderFormatters.formatCurrency(BigDecimal.ZERO))
        assertEquals("77.100 đ", OrderFormatters.formatCurrency(BigDecimal("77100.00")))
        assertEquals("1.250.000 đ", OrderFormatters.formatCurrency(BigDecimal("1250000")))
    }

    @Test
    fun tc10OrderFormattersFormatDateTimeParsesIsoAndHandlesEmptySafely() {
        assertEquals(
            "16/12/2026 • 08:30",
            OrderFormatters.formatDateTime("2026-12-16T08:30:00")
        )
        assertEquals(
            "16/12/2026 • 14:05",
            OrderFormatters.formatDateTime("2026-12-16T14:05:45.123")
        )
        assertEquals("Chưa cập nhật", OrderFormatters.formatDateTime(""))
        assertEquals("Chưa cập nhật", OrderFormatters.formatDateTime(null))
    }

    @Test
    fun tc11OrderFormattersPaymentMethodLabelsCoverAllBackendMethods() {
        assertEquals(
            "Thanh toán khi nhận hàng (COD)",
            OrderFormatters.getPaymentMethodLabel("COD")
        )
        assertEquals("Ví điện tử", OrderFormatters.getPaymentMethodLabel("EWALLET"))
        assertEquals("Thẻ ngân hàng", OrderFormatters.getPaymentMethodLabel("CARD"))
        assertEquals(
            "Chuyển khoản ngân hàng",
            OrderFormatters.getPaymentMethodLabel("BANK_TRANSFER")
        )
    }

    @Test
    fun tc12OrderFormattersPaymentStatusLabelsCoverAllPaymentStates() {
        assertEquals("Chưa thanh toán", OrderFormatters.getPaymentStatusLabel("UNPAID"))
        assertEquals("Chờ thanh toán", OrderFormatters.getPaymentStatusLabel("PENDING"))
        assertEquals("Đã thanh toán", OrderFormatters.getPaymentStatusLabel("PAID"))
        assertEquals("Đã thanh toán", OrderFormatters.getPaymentStatusLabel("SUCCESS"))
        assertEquals("Thanh toán thất bại", OrderFormatters.getPaymentStatusLabel("FAILED"))
        assertEquals("Đã hoàn tiền", OrderFormatters.getPaymentStatusLabel("REFUNDED"))
    }
}
