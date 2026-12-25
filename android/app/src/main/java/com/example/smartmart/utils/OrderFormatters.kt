package com.example.smartmart.utils

import com.example.smartmart.model.OrderStatusFilterOption
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Bộ hàm tiện ích thuần Kotlin (Pure Kotlin) xử lý định dạng hiển thị và quy tắc trạng thái đơn hàng.
 *
 * Lý do tách riêng ra khỏi Composable UI (theo Coding Conventions của nhóm):
 * 1. Giữ giao diện Compose gọn nhẹ, không chứa logic nghiệp vụ.
 * 2. Dễ dàng viết Unit Test bằng JUnit 4 nhanh và chính xác mà không phụ thuộc Android Emulator.
 */
object OrderFormatters {

    /** Tập hợp 7 mã trạng thái đơn hàng hợp lệ theo ràng buộc SQL Server CK_Orders_Status và Backend. */
    val VALID_ORDER_STATUSES: Set<String> = setOf(
        "PENDING",
        "CONFIRMED",
        "PREPARING",
        "SHIPPING",
        "DELIVERED",
        "CANCELLED",
        "REFUNDED"
    )

    /** Các bước chuẩn trên thanh tiến trình giao hàng (Stepper) của màn hình SWA-29. */
    val TRACKING_PIPELINE_STEPS: List<Pair<String, String>> = listOf(
        "PENDING" to "Chờ xác nhận",
        "CONFIRMED" to "Đã xác nhận",
        "PREPARING" to "Chuẩn bị hàng",
        "SHIPPING" to "Đang giao",
        "DELIVERED" to "Đã giao"
    )

    /** Danh sách bộ lọc trạng thái hiển thị trên màn hình Lịch sử mua hàng của khách (SWA-31). */
    val CUSTOMER_STATUS_FILTERS: List<OrderStatusFilterOption> = listOf(
        OrderStatusFilterOption(null, "Tất cả"),
        OrderStatusFilterOption("PENDING", "Chờ xác nhận"),
        OrderStatusFilterOption("CONFIRMED", "Đã xác nhận"),
        OrderStatusFilterOption("PREPARING", "Chuẩn bị hàng"),
        OrderStatusFilterOption("SHIPPING", "Đang giao"),
        OrderStatusFilterOption("DELIVERED", "Đã giao"),
        OrderStatusFilterOption("CANCELLED", "Đã hủy")
    )

    /** Danh sách bộ lọc đầy đủ 7 trạng thái cho Quản trị viên (SWA-54). */
    val ADMIN_STATUS_FILTERS: List<OrderStatusFilterOption> = listOf(
        OrderStatusFilterOption(null, "Tất cả"),
        OrderStatusFilterOption("PENDING", "Chờ xác nhận"),
        OrderStatusFilterOption("CONFIRMED", "Đã xác nhận"),
        OrderStatusFilterOption("PREPARING", "Chuẩn bị hàng"),
        OrderStatusFilterOption("SHIPPING", "Đang giao"),
        OrderStatusFilterOption("DELIVERED", "Đã giao"),
        OrderStatusFilterOption("CANCELLED", "Đã hủy"),
        OrderStatusFilterOption("REFUNDED", "Hoàn tiền")
    )

    private val DISPLAY_DATE_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm")

    /**
     * Định dạng số tiền [BigDecimal] sang chuỗi tiền Việt Nam đồng nhất toàn ứng dụng.
     * Ví dụ: BigDecimal("77100.00") -> "77.100 đ"
     */
    fun formatCurrency(amount: BigDecimal?): String {
        val safeAmount = (amount ?: BigDecimal.ZERO)
            .setScale(0, RoundingMode.HALF_UP)

        val symbols = DecimalFormatSymbols(Locale.forLanguageTag("vi-VN")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val formatter = DecimalFormat("#,##0", symbols)
        return "${formatter.format(safeAmount)} đ"
    }

    /**
     * Chuyển chuỗi thời gian ISO-8601 từ Spring Boot (ví dụ "2026-12-16T14:30:05.123")
     * sang dạng dễ đọc cho người dùng Việt Nam ("16/12/2026 • 14:30").
     * Nếu chuỗi rỗng hoặc không đúng chuẩn ISO, hàm trả về giá trị dự phòng an toàn, không ném lỗi.
     */
    fun formatDateTime(rawDateTime: String?): String {
        val cleaned = rawDateTime?.trim().orEmpty()
        if (cleaned.isEmpty()) {
            return "Chưa cập nhật"
        }

        return try {
            LocalDateTime.parse(cleaned).format(DISPLAY_DATE_TIME_FORMATTER)
        } catch (_: Exception) {
            try {
                OffsetDateTime.parse(cleaned)
                    .toLocalDateTime()
                    .format(DISPLAY_DATE_TIME_FORMATTER)
            } catch (_: Exception) {
                // Dự phòng khi chuỗi có định dạng khác, cắt ngắn gọn để tránh vỡ giao diện
                cleaned.replace('T', ' ').take(16)
            }
        }
    }

    /**
     * Ánh xạ mã trạng thái đơn hàng từ Backend sang nhãn tiếng Việt dễ hiểu.
     */
    fun getOrderStatusLabel(status: String?): String {
        return when (status?.trim()?.uppercase(Locale.ROOT)) {
            "PENDING" -> "Chờ xác nhận"
            "CONFIRMED" -> "Đã xác nhận"
            "PREPARING" -> "Đang chuẩn bị hàng"
            "SHIPPING" -> "Đang giao hàng"
            "DELIVERED" -> "Đã giao thành công"
            "CANCELLED" -> "Đã hủy"
            "REFUNDED" -> "Đã hoàn tiền"
            else -> "Không xác định"
        }
    }

    /**
     * Mô tả giải thích chi tiết trạng thái hiện tại cho khách hàng ở màn hình Theo dõi đơn (SWA-29).
     */
    fun getOrderStatusDescription(status: String?): String {
        return when (status?.trim()?.uppercase(Locale.ROOT)) {
            "PENDING" -> "Đơn hàng đã được tiếp nhận và đang chờ quản trị viên SmartMart xác nhận."
            "CONFIRMED" -> "Đơn hàng đã được xác nhận hợp lệ và chuyển sang bộ phận kho chuẩn bị."
            "PREPARING" -> "Nhân viên kho đang đóng gói và kiểm tra chất lượng sản phẩm của bạn."
            "SHIPPING" -> "Đơn hàng đang trên đường vận chuyển tới địa chỉ nhận hàng của bạn."
            "DELIVERED" -> "Đơn hàng đã giao thành công. Cảm ơn bạn đã mua sắm tại SmartMart!"
            "CANCELLED" -> "Đơn hàng này đã bị hủy. Số lượng sản phẩm đã được hoàn trả về kho."
            "REFUNDED" -> "Đơn hàng đã được xử lý hoàn tiền theo quy định của hệ thống."
            else -> "Hệ thống đang đồng bộ thông tin trạng thái đơn hàng."
        }
    }

    /**
     * Ánh xạ trạng thái thanh toán từ bảng Orders / Payments sang tiếng Việt.
     */
    fun getPaymentStatusLabel(paymentStatus: String?): String {
        return when (paymentStatus?.trim()?.uppercase(Locale.ROOT)) {
            "UNPAID" -> "Chưa thanh toán"
            "PENDING" -> "Chờ thanh toán"
            "PAID", "SUCCESS" -> "Đã thanh toán"
            "FAILED" -> "Thanh toán thất bại"
            "REFUNDED" -> "Đã hoàn tiền"
            else -> "Chưa xác định"
        }
    }

    /**
     * Ánh xạ phương thức thanh toán sang nhãn tiếng Việt.
     */
    fun getPaymentMethodLabel(paymentMethod: String?): String {
        return when (paymentMethod?.trim()?.uppercase(Locale.ROOT)) {
            "COD" -> "Thanh toán khi nhận hàng (COD)"
            "EWALLET" -> "Ví điện tử"
            "CARD" -> "Thẻ ngân hàng"
            "BANK_TRANSFER" -> "Chuyển khoản ngân hàng"
            else -> paymentMethod?.takeIf { it.isNotBlank() } ?: "Thanh toán khi nhận hàng (COD)"
        }
    }

    /**
     * Xác định chỉ số bước hiện tại (0..4) trên thanh tiến trình 5 bước của SWA-29.
     * Trả về -1 nếu đơn hàng đã bị hủy (CANCELLED) hoặc hoàn tiền (REFUNDED).
     */
    fun getTrackingStepIndex(status: String?): Int {
        val normalized = status?.trim()?.uppercase(Locale.ROOT) ?: return 0
        if (normalized == "CANCELLED" || normalized == "REFUNDED") {
            return -1
        }
        val index = TRACKING_PIPELINE_STEPS.indexOfFirst { it.first == normalized }
        return if (index >= 0) index else 0
    }

    /**
     * Kiểm tra đơn hàng có thuộc nhánh kết thúc đặc biệt (Hủy hoặc Hoàn tiền) hay không.
     */
    fun isCancelledOrRefunded(status: String?): Boolean {
        val normalized = status?.trim()?.uppercase(Locale.ROOT)
        return normalized == "CANCELLED" || normalized == "REFUNDED"
    }

    /**
     * Quy tắc nghiệp vụ SWA-56 (khớp với OrderService.confirmOrder của Nhân):
     * Chỉ đơn hàng đang ở trạng thái PENDING mới được phép Xác nhận.
     */
    fun canAdminConfirm(status: String?): Boolean {
        return status?.trim()?.uppercase(Locale.ROOT) == "PENDING"
    }

    /**
     * Quy tắc nghiệp vụ SWA-57 (khớp với OrderService.cancelOrder của Nhân):
     * Chỉ đơn hàng đang ở trạng thái PENDING mới được phép Hủy và hoàn trả tồn kho.
     */
    fun canAdminCancel(status: String?): Boolean {
        return status?.trim()?.uppercase(Locale.ROOT) == "PENDING"
    }

    /**
     * Chuẩn hóa tham số lọc trạng thái trước khi gửi lên API:
     * - null hoặc chuỗi trắng -> null (lấy tất cả đơn hàng).
     * - Chuỗi khác -> viết hoa, cắt khoảng trắng thừa.
     */
    fun normalizeStatusFilter(status: String?): String? {
        return status?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.ROOT)
    }

    /**
     * Kiểm tra mã lọc trạng thái có hợp lệ theo danh sách Backend quy định hay không.
     * Giá trị null (nghĩa là lọc "Tất cả") luôn được xem là hợp lệ.
     */
    fun isValidStatusFilter(status: String?): Boolean {
        val normalized = normalizeStatusFilter(status) ?: return true
        return normalized in VALID_ORDER_STATUSES
    }
}
