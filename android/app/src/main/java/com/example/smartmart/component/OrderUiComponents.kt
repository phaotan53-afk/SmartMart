package com.example.smartmart.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.utils.OrderFormatters
import java.math.BigDecimal
import java.util.Locale

/**
 * Các thành phần giao diện dùng chung (Shared UI Components) cho các màn hình Đơn hàng Sprint 3.
 *
 * Việc gom các khối UI lặp lại (nhãn trạng thái, dòng tiền tệ, thanh phân trang, màn hình Loading/Empty/Error)
 * vào một nơi giúp mã nguồn ngắn gọn, đồng bộ màu sắc thương hiệu SmartMart và dễ bảo trì cho người mới.
 */

internal val OrderBrandGreen = Color(0xFF16A34A)
internal val OrderBrandDarkGreen = Color(0xFF15803D)
internal val OrderScreenBg = Color(0xFFF8FAF9)
internal val OrderTextPrimary = Color(0xFF111827)
internal val OrderTextSecondary = Color(0xFF64748B)
internal val OrderBorderLight = Color(0xFFE5E7EB)
internal val OrderDangerRed = Color(0xFFDC2626)

/**
 * Nhãn hiển thị trạng thái đơn hàng có màu ngữ nghĩa trực quan:
 * - Chờ xác nhận (PENDING): Vàng cam
 * - Đã xác nhận / Chuẩn bị / Đang giao: Xanh dương
 * - Đã giao (DELIVERED): Xanh lá SmartMart
 * - Đã hủy / Hoàn tiền: Đỏ / Xám
 */
@Composable
fun OrderStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val normalized = status.trim().uppercase(Locale.ROOT)

    val (backgroundColor, contentColor) = when (normalized) {
        "PENDING" -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        "CONFIRMED", "PREPARING" -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
        "SHIPPING" -> Color(0xFFE0E7FF) to Color(0xFF4338CA)
        "DELIVERED" -> Color(0xFFDCFCE7) to Color(0xFF15803D)
        "CANCELLED" -> Color(0xFFFEE2E2) to Color(0xFFB91C1C)
        "REFUNDED" -> Color(0xFFF1F5F9) to Color(0xFF475569)
        else -> Color(0xFFF3F4F6) to OrderTextSecondary
    }

    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = OrderFormatters.getOrderStatusLabel(normalized),
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Nhãn nhỏ hiển thị trạng thái thanh toán của đơn hàng.
 */
@Composable
fun PaymentStatusBadge(
    paymentStatus: String,
    modifier: Modifier = Modifier
) {
    val normalized = paymentStatus.trim().uppercase(Locale.ROOT)
    val (bg, fg) = when (normalized) {
        "PAID", "SUCCESS" -> Color(0xFFECFDF5) to Color(0xFF047857)
        "FAILED" -> Color(0xFFFEF2F2) to Color(0xFFB91C1C)
        else -> Color(0xFFF8FAFC) to Color(0xFF475569)
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, OrderBorderLight)
    ) {
        Text(
            text = OrderFormatters.getPaymentStatusLabel(normalized),
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Một dòng hiển thị cặp Nhãn - Số tiền trong bảng tổng kết tài chính đơn hàng.
 */
@Composable
fun OrderMoneySummaryRow(
    label: String,
    amount: BigDecimal,
    isNegativeDiscount: Boolean = false,
    isHighlightTotal: Boolean = false
) {
    val displayAmount = if (isNegativeDiscount && amount.signum() > 0) {
        "-${OrderFormatters.formatCurrency(amount)}"
    } else {
        OrderFormatters.formatCurrency(amount)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = if (isHighlightTotal) 15.sp else 13.sp,
            fontWeight = if (isHighlightTotal) FontWeight.Bold else FontWeight.Normal,
            color = if (isHighlightTotal) OrderTextPrimary else OrderTextSecondary
        )

        Text(
            text = displayAmount,
            fontSize = if (isHighlightTotal) 17.sp else 14.sp,
            fontWeight = if (isHighlightTotal) FontWeight.Bold else FontWeight.SemiBold,
            color = when {
                isHighlightTotal -> OrderBrandGreen
                isNegativeDiscount && amount.signum() > 0 -> OrderDangerRed
                else -> OrderTextPrimary
            }
        )
    }
}

/**
 * Thanh điều hướng phân trang dùng chung cho danh sách đơn hàng Khách hàng (SWA-31) và Quản trị (SWA-54).
 */
@Composable
fun OrderPaginationBar(
    currentPage: Int,
    totalPages: Int,
    isFirst: Boolean,
    isLast: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (totalPages <= 1) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("order_pagination_bar"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPreviousClick,
            enabled = !isFirst && currentPage > 0,
            modifier = Modifier.testTag("order_prev_page_btn")
        ) {
            Text("Trước")
        }

        Text(
            text = "  Trang ${currentPage + 1} / $totalPages  ",
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = OrderTextPrimary
        )

        Button(
            onClick = onNextClick,
            enabled = !isLast && currentPage + 1 < totalPages,
            colors = ButtonDefaults.buttonColors(containerColor = OrderBrandGreen),
            modifier = Modifier.testTag("order_next_page_btn")
        ) {
            Text("Tiếp")
        }
    }
}

/**
 * Khung hiển thị trạng thái Đang tải dữ liệu (Loading).
 */
@Composable
fun OrderLoadingView(
    message: String = "Đang tải dữ liệu đơn hàng..."
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("order_loading_state"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = OrderBrandGreen)
            Text(
                text = message,
                color = OrderTextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

/**
 * Khung hiển thị trạng thái Lỗi thân thiện kèm nút Thử lại (không bao giờ lộ stack trace).
 */
@Composable
fun OrderErrorView(
    errorMessage: String,
    onRetryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("order_error_state"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Không thể tải dữ liệu",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = OrderTextPrimary
            )
            Text(
                text = errorMessage,
                fontSize = 13.sp,
                color = OrderTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetryClick,
                colors = ButtonDefaults.buttonColors(containerColor = OrderBrandGreen),
                modifier = Modifier.testTag("order_retry_btn")
            ) {
                Text("Thử lại")
            }
        }
    }
}

/**
 * Khung hiển thị khi danh sách đơn hàng trống.
 */
@Composable
fun OrderEmptyView(
    emoji: String = "📦",
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("order_empty_state"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = emoji, fontSize = 52.sp)
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = OrderTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = OrderTextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onActionClick,
                    colors = ButtonDefaults.buttonColors(containerColor = OrderBrandGreen)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
