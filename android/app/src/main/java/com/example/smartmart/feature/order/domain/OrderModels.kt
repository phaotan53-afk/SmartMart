package com.example.smartmart.feature.order.domain

import java.math.BigDecimal

/**
 * Dữ liệu lịch sử, chi tiết và tiến trình đơn hàng của khách (SWA-29, SWA-31, SWA-32).
 *
 * @author Lê Tuấn Thành
 */
data class OrderItemDto(
    val productId: Long = 0L,
    val productName: String = "",
    val unitPrice: BigDecimal = BigDecimal.ZERO,
    val quantity: Int = 0,
    val lineTotal: BigDecimal = BigDecimal.ZERO
)

/**
 * Mô hình đơn hàng dành cho Khách hàng (khớp với OrderResponse của Y Kyly Mlô).
 * Dùng chung cho danh sách lịch sử mua hàng (SWA-31) và màn hình chi tiết đơn đã mua (SWA-32).
 */
data class CustomerOrderDto(
    val orderId: Long = 0L,
    val orderCode: String = "",
    val orderStatus: String = "PENDING",
    val paymentStatus: String = "UNPAID",
    val paymentMethod: String = "COD",
    val subtotal: BigDecimal = BigDecimal.ZERO,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val shippingFee: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = BigDecimal.ZERO,
    val shippingAddress: String = "",
    val customerNote: String? = null,
    val createdAt: String = "",
    val items: List<OrderItemDto> = emptyList()
)

/**
 * Một mốc thay đổi trạng thái trong lịch sử xử lý đơn hàng (khớp với OrderStatusHistoryDto).
 */
data class OrderStatusHistoryItemDto(
    val oldStatus: String? = null,
    val newStatus: String = "PENDING",
    val note: String? = null,
    val changedAt: String = ""
)

/**
 * Phản hồi truy vấn trạng thái đơn hàng hiện tại kèm lịch sử chuyển trạng thái (SWA-29).
 * Khớp 100% với OrderStatusResponse từ endpoint GET /api/orders/{orderId}/status.
 */
data class OrderStatusDto(
    val orderId: Long = 0L,
    val orderCode: String = "",
    val orderStatus: String = "PENDING",
    val paymentStatus: String = "UNPAID",
    val history: List<OrderStatusHistoryItemDto> = emptyList()
)

/** Kết quả phân trang của danh sách đơn khách hàng và quản trị. */
data class OrderPageDto<T>(
    val content: List<T> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val totalElements: Long = 0L,
    val size: Int = 10,
    val first: Boolean = true,
    val last: Boolean = true,
    val empty: Boolean = true
)
