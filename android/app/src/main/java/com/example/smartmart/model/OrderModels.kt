package com.example.smartmart.model

import java.math.BigDecimal

/**
 * Các mô hình dữ liệu (DTO) phục vụ Sprint 3 - Nhiệm vụ Android của Thành:
 * - Nhóm B (Khách hàng): SWA-29 (Trạng thái đơn), SWA-31 (Lịch sử mua hàng), SWA-32 (Chi tiết đơn).
 * - Nhóm C (Quản trị viên): SWA-54 (Danh sách đơn), SWA-55 (Chi tiết đơn quản trị),
 *   SWA-56 (Xác nhận đơn), SWA-57 (Hủy đơn & hoàn kho).
 *
 * Lưu ý cho người mới:
 * 1. Tên các thuộc tính dưới đây khớp 100% với JSON trả về từ Backend Spring Boot
 *    của Ykly Mlô (OrderController) và Nhân (AdminOrderController).
 * 2. Kiểu tiền tệ dùng [BigDecimal] thay vì Double để tránh sai số làm tròn số thực.
 * 3. Trường thời gian (createdAt, changedAt) nhận dưới dạng [String] chuẩn ISO-8601 từ Backend
 *    (ví dụ: "2026-12-16T09:30:00") để Gson giải mã an toàn trên mọi phiên bản Android,
 *    sau đó dùng OrderFormatters để hiển thị đẹp cho người dùng.
 */

/**
 * Thông tin từng dòng sản phẩm nằm trong đơn hàng (khớp với OrderItemResponse phía Backend).
 */
data class OrderItemDto(
    val productId: Long = 0L,
    val productName: String = "",
    val unitPrice: BigDecimal = BigDecimal.ZERO,
    val quantity: Int = 0,
    val lineTotal: BigDecimal = BigDecimal.ZERO
)

/**
 * Mô hình đơn hàng dành cho Khách hàng (khớp với OrderResponse của Ykly Mlô).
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

/**
 * Tóm tắt một đơn hàng trong danh sách quản trị (SWA-54).
 * Khớp 100% với AdminOrderSummaryResponse của Nhân (GET /api/admin/orders).
 */
data class AdminOrderSummaryDto(
    val orderId: Long = 0L,
    val orderCode: String = "",
    val customerId: Long = 0L,
    val customerName: String = "",
    val customerEmail: String = "",
    val orderStatus: String = "PENDING",
    val paymentStatus: String = "UNPAID",
    val subtotal: BigDecimal = BigDecimal.ZERO,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val shippingFee: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = BigDecimal.ZERO,
    val createdAt: String = ""
)

/**
 * Chi tiết đầy đủ của đơn hàng phục vụ Quản trị viên kiểm tra và xử lý (SWA-55, SWA-56, SWA-57).
 * Khớp 100% với AdminOrderDetailResponse của Nhân (GET/POST /api/admin/orders/{orderId}...).
 */
data class AdminOrderDetailDto(
    val orderId: Long = 0L,
    val orderCode: String = "",
    val customerId: Long = 0L,
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String? = null,
    val items: List<OrderItemDto> = emptyList(),
    val shippingAddress: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val voucherId: Long? = null,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val subtotal: BigDecimal = BigDecimal.ZERO,
    val shippingFee: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = BigDecimal.ZERO,
    val orderStatus: String = "PENDING",
    val paymentStatus: String = "UNPAID",
    val paymentMethod: String = "COD",
    val customerNote: String? = null,
    val createdAt: String = ""
)

/**
 * Khung dữ liệu phân trang dùng chung cho cả API khách hàng (/api/orders)
 * và API quản trị (/api/admin/orders).
 *
 * Lưu ý quan trọng: Backend OrderService trả về khóa JSON tên là "currentPage"
 * (không phải "number"), nên thuộc tính ở đây đặt đúng là [currentPage] để đồng bộ.
 */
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

/**
 * Mô tả một lựa chọn chip lọc trạng thái đơn hàng trên giao diện.
 * @param apiCode Giá trị gửi lên query param `status` của Backend (null nếu chọn "Tất cả").
 * @param label Nhãn tiếng Việt thân thiện hiển thị trên chip lọc.
 */
data class OrderStatusFilterOption(
    val apiCode: String?,
    val label: String
)
