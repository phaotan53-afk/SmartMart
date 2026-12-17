package com.example.smartmart

import com.example.smartmart.model.AdminOrderDetailDto
import com.example.smartmart.model.AdminOrderSummaryDto
import com.example.smartmart.model.CustomerOrderDto
import com.example.smartmart.model.OrderItemDto
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.model.OrderStatusDto
import com.example.smartmart.model.OrderStatusHistoryItemDto
import com.example.smartmart.repository.AdminOrderGateway
import com.example.smartmart.repository.AdminOrderMutationResult
import com.example.smartmart.repository.CustomerOrderGateway
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.math.BigDecimal

/**
 * Bộ dữ liệu mẫu và công cụ giả lập HTTP Offline dùng chung cho 7 bộ Unit Test Sprint 3 của Thành.
 *
 * Thiết kế dành cho người mới dễ đọc và tái sử dụng:
 * 1. [OfflineOrderHttpServer]: Kiểm tra hợp đồng Retrofit thật (HTTP Method, Path, Query, JSON parsing,
 *    HTTP 200/400/401/403/404/500) hoàn toàn offline, không phụ thuộc máy chủ ngoài.
 * 2. [FakeCustomerOrderGateway] & [FakeAdminOrderGateway]: Kiểm tra toàn bộ luồng StateFlow của ViewModel.
 */
object Sprint3OrderTestFixtures {

    val gson = Gson()

    fun sampleItems(): List<OrderItemDto> = listOf(
        OrderItemDto(
            productId = 2L,
            productName = "Sữa tươi 1 lít",
            unitPrice = BigDecimal("32000.00"),
            quantity = 2,
            lineTotal = BigDecimal("64000.00")
        ),
        OrderItemDto(
            productId = 1L,
            productName = "Nước suối 500ml",
            unitPrice = BigDecimal("5000.00"),
            quantity = 1,
            lineTotal = BigDecimal("5000.00")
        )
    )

    fun sampleCustomerOrder(
        orderId: Long = 101L,
        orderCode: String = "SM-DEMO-0001",
        orderStatus: String = "PENDING",
        paymentStatus: String = "UNPAID",
        paymentMethod: String = "COD",
        discountAmount: BigDecimal = BigDecimal("6900.00"),
        customerNote: String? = "Giao giờ hành chính"
    ): CustomerOrderDto = CustomerOrderDto(
        orderId = orderId,
        orderCode = orderCode,
        orderStatus = orderStatus,
        paymentStatus = paymentStatus,
        paymentMethod = paymentMethod,
        subtotal = BigDecimal("69000.00"),
        discountAmount = discountAmount,
        shippingFee = BigDecimal("15000.00"),
        totalAmount = BigDecimal("69000.00")
            .subtract(discountAmount)
            .add(BigDecimal("15000.00")),
        shippingAddress = "123 Đường Nguyễn Huệ, Phường Trần Phú, Quy Nhơn, Gia Lai",
        customerNote = customerNote,
        createdAt = "2026-12-16T08:30:00",
        items = sampleItems()
    )

    fun sampleOrderStatus(
        orderId: Long = 101L,
        orderCode: String = "SM-DEMO-0001",
        orderStatus: String = "CONFIRMED",
        paymentStatus: String = "UNPAID"
    ): OrderStatusDto = OrderStatusDto(
        orderId = orderId,
        orderCode = orderCode,
        orderStatus = orderStatus,
        paymentStatus = paymentStatus,
        history = listOf(
            OrderStatusHistoryItemDto(
                oldStatus = null,
                newStatus = "PENDING",
                note = "Khởi tạo đơn hàng mới từ giỏ hàng",
                changedAt = "2026-12-16T08:30:00"
            ),
            OrderStatusHistoryItemDto(
                oldStatus = "PENDING",
                newStatus = "CONFIRMED",
                note = "Đơn hàng được quản trị viên xác nhận",
                changedAt = "2026-12-16T09:00:00"
            )
        )
    )

    fun sampleAdminSummary(
        orderId: Long = 201L,
        orderCode: String = "SM-DEMO-0002",
        customerName: String = "Trần Hoàng Nam",
        customerEmail: String = "khach2@smartmart.local",
        orderStatus: String = "PENDING",
        paymentStatus: String = "UNPAID"
    ): AdminOrderSummaryDto = AdminOrderSummaryDto(
        orderId = orderId,
        orderCode = orderCode,
        customerId = 4L,
        customerName = customerName,
        customerEmail = customerEmail,
        orderStatus = orderStatus,
        paymentStatus = paymentStatus,
        subtotal = BigDecimal("145000.00"),
        discountAmount = BigDecimal.ZERO,
        shippingFee = BigDecimal("15000.00"),
        totalAmount = BigDecimal("160000.00"),
        createdAt = "2026-12-16T10:15:00"
    )

    fun sampleAdminDetail(
        orderId: Long = 201L,
        orderCode: String = "SM-DEMO-0002",
        orderStatus: String = "PENDING",
        paymentStatus: String = "UNPAID"
    ): AdminOrderDetailDto = AdminOrderDetailDto(
        orderId = orderId,
        orderCode = orderCode,
        customerId = 4L,
        customerName = "Trần Hoàng Nam",
        customerEmail = "khach2@smartmart.local",
        customerPhone = "0900000004",
        items = sampleItems(),
        shippingAddress = "45 Đường Lê Lợi, Phường Lê Lợi, Quy Nhơn, Gia Lai",
        recipientName = "Trần Hoàng Nam",
        recipientPhone = "0900000004",
        voucherId = 1L,
        discountAmount = BigDecimal("6900.00"),
        subtotal = BigDecimal("69000.00"),
        shippingFee = BigDecimal("15000.00"),
        totalAmount = BigDecimal("77100.00"),
        orderStatus = orderStatus,
        paymentStatus = paymentStatus,
        paymentMethod = "COD",
        customerNote = "Đơn hàng mẫu đang chờ xác nhận",
        createdAt = "2026-12-16T10:15:00"
    )

    /**
     * Máy chủ HTTP nội bộ (Interceptor) giúp kiểm tra chính xác URL, HTTP Method, Query Params,
     * JSON Deserialization và Error Mapping của Retrofit mà không cần mạng thật.
     */
    class OfflineOrderHttpServer {
        var lastRequest: Request? = null
        var statusCode: Int = 200
        var responseJson: String = """{"success":true,"message":"OK","data":null}"""
        var networkFailure: IOException? = null

        val retrofit: Retrofit = Retrofit.Builder()
            .baseUrl("http://localhost/")
            .client(
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        lastRequest = chain.request()
                        networkFailure?.let { throw it }

                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(statusCode)
                            .message("HTTP $statusCode")
                            .body(
                                responseJson.toResponseBody(
                                    "application/json;charset=UTF-8".toMediaType()
                                )
                            )
                            .build()
                    }
                    .build()
            )
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /**
     * Gateway giả lập cho kiểm thử CustomerOrderViewModel (SWA-29, SWA-31, SWA-32).
     */
    class FakeCustomerOrderGateway : CustomerOrderGateway {
        var historyCalls = 0
        var detailCalls = 0
        var statusCalls = 0

        var lastRequestedPage: Int? = null
        var lastRequestedSize: Int? = null
        var lastRequestedStatus: String? = null
        var lastRequestedOrderId: Long? = null

        var historyResult: Result<OrderPageDto<CustomerOrderDto>> = Result.success(
            OrderPageDto(
                content = listOf(sampleCustomerOrder()),
                currentPage = 0,
                totalPages = 1,
                totalElements = 1L,
                size = 10,
                first = true,
                last = true,
                empty = false
            )
        )

        var detailResult: Result<CustomerOrderDto> = Result.success(sampleCustomerOrder())
        var statusResult: Result<OrderStatusDto> = Result.success(sampleOrderStatus())

        override suspend fun getCustomerOrders(
            page: Int,
            size: Int,
            status: String?
        ): Result<OrderPageDto<CustomerOrderDto>> {
            historyCalls++
            lastRequestedPage = page
            lastRequestedSize = size
            lastRequestedStatus = status
            return historyResult
        }

        override suspend fun getCustomerOrderDetail(orderId: Long): Result<CustomerOrderDto> {
            detailCalls++
            lastRequestedOrderId = orderId
            return detailResult
        }

        override suspend fun getCustomerOrderStatus(orderId: Long): Result<OrderStatusDto> {
            statusCalls++
            lastRequestedOrderId = orderId
            return statusResult
        }
    }

    /**
     * Gateway giả lập cho kiểm thử AdminOrderViewModel (SWA-54, SWA-55, SWA-56, SWA-57).
     */
    class FakeAdminOrderGateway : AdminOrderGateway {
        var listCalls = 0
        var detailCalls = 0
        var confirmCalls = 0
        var cancelCalls = 0

        var lastPage: Int? = null
        var lastSize: Int? = null
        var lastStatus: String? = null
        var lastOrderId: Long? = null

        var listResult: Result<OrderPageDto<AdminOrderSummaryDto>> = Result.success(
            OrderPageDto(
                content = listOf(
                    sampleAdminSummary(orderId = 201L, orderCode = "SM-DEMO-0002", orderStatus = "PENDING"),
                    sampleAdminSummary(
                        orderId = 202L,
                        orderCode = "SM-DEMO-0001",
                        customerName = "Nguyễn Minh Anh",
                        customerEmail = "khach1@smartmart.local",
                        orderStatus = "DELIVERED",
                        paymentStatus = "PAID"
                    )
                ),
                currentPage = 0,
                totalPages = 1,
                totalElements = 2L,
                size = 10,
                first = true,
                last = true,
                empty = false
            )
        )

        var detailResult: Result<AdminOrderDetailDto> = Result.success(
            sampleAdminDetail(orderId = 201L, orderStatus = "PENDING")
        )

        var confirmResult: Result<AdminOrderMutationResult> = Result.success(
            AdminOrderMutationResult(
                order = sampleAdminDetail(orderId = 201L, orderStatus = "CONFIRMED"),
                message = "Đã xác nhận đơn hàng"
            )
        )

        var cancelResult: Result<AdminOrderMutationResult> = Result.success(
            AdminOrderMutationResult(
                order = sampleAdminDetail(orderId = 201L, orderStatus = "CANCELLED"),
                message = "Đã hủy đơn hàng và hoàn kho"
            )
        )

        override suspend fun getAdminOrders(
            page: Int,
            size: Int,
            status: String?
        ): Result<OrderPageDto<AdminOrderSummaryDto>> {
            listCalls++
            lastPage = page
            lastSize = size
            lastStatus = status
            return listResult
        }

        override suspend fun getAdminOrderDetail(orderId: Long): Result<AdminOrderDetailDto> {
            detailCalls++
            lastOrderId = orderId
            return detailResult
        }

        override suspend fun confirmOrder(orderId: Long): Result<AdminOrderMutationResult> {
            confirmCalls++
            lastOrderId = orderId
            return confirmResult
        }

        override suspend fun cancelOrder(orderId: Long): Result<AdminOrderMutationResult> {
            cancelCalls++
            lastOrderId = orderId
            return cancelResult
        }
    }
}
