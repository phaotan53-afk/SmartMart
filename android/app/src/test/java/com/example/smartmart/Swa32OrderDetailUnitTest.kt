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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.math.BigDecimal

/**
 * Bộ Unit Test kiểm thử đầy đủ cho **User Story SWA-32 – Xem chi tiết đơn hàng đã mua** (Thành - Android Developer).
 *
 * Phạm vi kiểm thử:
 * 1. Hợp đồng HTTP `GET /api/orders/{orderId}` và giải mã chính xác từng dòng sản phẩm (`OrderItemDto`),
 *    đơn giá, số lượng, thành tiền, giảm giá voucher, phí giao hàng và tổng thanh toán (`BigDecimal`).
 * 2. Luồng ViewModel tải chi tiết đơn hàng thành công và đặt lại trạng thái (`resetDetailState`).
 * 3. Bảo vệ quyền truy cập: chặn khách xem đơn không thuộc tài khoản của mình (HTTP 400/403/404).
 * 4. Kiểm tra định dạng tiền tệ Việt Nam (`formatCurrency`), ngày giờ (`formatDateTime`) và phương thức thanh toán.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Swa32OrderDetailUnitTest {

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
    fun tc01_httpContract_getCustomerOrderDetail_parsesProductsAndMoneyAccurately() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc02_viewModel_loadOrderDetail_emitsSuccessWithFullItems() {
        viewModel.loadOrderDetail(101L)
        assertTrue(viewModel.orderDetailState.value is UiState.Loading)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.orderDetailState.value as UiState.Success
        assertEquals("SM-DEMO-0001", state.data.orderCode)
        assertEquals(3, state.data.items.sumOf { it.quantity })
        assertEquals(1, gateway.detailCalls)
    }

    @Test
    fun tc03_viewModel_loadOrderDetail_handlesNullCustomerNoteAndZeroDiscount() {
        gateway.detailResult = Result.success(
            Sprint3OrderTestFixtures.sampleCustomerOrder(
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
    fun tc04_viewModel_loadOrderDetail_rejectsZeroAndNegativeOrderId() {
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
    fun tc05_repository_getOrderDetail_rejectsUnauthorizedAccessToOtherCustomerOrder() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc06_repository_getOrderDetail_mapsHttp404ToNotFoundMessage() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
        server.statusCode = 404
        server.responseJson = """{}"""

        val repository = OrderRepository(server.retrofit.create(OrderApiService::class.java))
        val result = repository.getCustomerOrderDetail(404L)

        assertTrue(result.isFailure)
        assertEquals("Không tìm thấy dữ liệu.", result.exceptionOrNull()?.message)
    }

    @Test
    fun tc07_repository_getOrderDetail_mapsNetworkIOExceptionCleanly() = runBlocking {
        val server = Sprint3OrderTestFixtures.OfflineOrderHttpServer()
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
    fun tc08_viewModel_resetDetailState_returnsToIdle() {
        viewModel.loadOrderDetail(101L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.orderDetailState.value is UiState.Success)

        viewModel.resetDetailState()
        assertTrue(viewModel.orderDetailState.value is UiState.Idle)
    }

    @Test
    fun tc09_orderFormatters_formatCurrency_formatsVietnameseDongProperly() {
        assertEquals("0 đ", OrderFormatters.formatCurrency(null))
        assertEquals("0 đ", OrderFormatters.formatCurrency(BigDecimal.ZERO))
        assertEquals("77.100 đ", OrderFormatters.formatCurrency(BigDecimal("77100.00")))
        assertEquals("1.250.000 đ", OrderFormatters.formatCurrency(BigDecimal("1250000")))
    }

    @Test
    fun tc10_orderFormatters_formatDateTime_parsesIsoAndHandlesEmptySafely() {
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
    fun tc11_orderFormatters_paymentMethodLabels_coverAllBackendMethods() {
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
    fun tc12_orderFormatters_paymentStatusLabels_coverAllPaymentStates() {
        assertEquals("Chưa thanh toán", OrderFormatters.getPaymentStatusLabel("UNPAID"))
        assertEquals("Chờ thanh toán", OrderFormatters.getPaymentStatusLabel("PENDING"))
        assertEquals("Đã thanh toán", OrderFormatters.getPaymentStatusLabel("PAID"))
        assertEquals("Đã thanh toán", OrderFormatters.getPaymentStatusLabel("SUCCESS"))
        assertEquals("Thanh toán thất bại", OrderFormatters.getPaymentStatusLabel("FAILED"))
        assertEquals("Đã hoàn tiền", OrderFormatters.getPaymentStatusLabel("REFUNDED"))
    }
}
