package com.example.smartmart.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.model.OrderStatusDto
import com.example.smartmart.model.OrderStatusHistoryItemDto
import com.example.smartmart.utils.OrderFormatters
import com.example.smartmart.utils.UiState
import com.example.smartmart.viewmodel.CustomerOrderViewModel

/**
 * Màn hình Xem trạng thái và tiến trình xử lý đơn hàng (**User Story SWA-29**).
 *
 * Chức năng chính:
 * 1. Gọi API `GET /api/orders/{orderId}/status` lấy trạng thái mới nhất từ Backend (Ykly Mlô).
 * 2. Hiển thị thẻ tóm tắt trạng thái hiện tại kèm câu giải thích dễ hiểu cho khách hàng.
 * 3. Hiển thị thanh tiến trình 5 bước chuẩn (`Chờ xác nhận` -> `Đã xác nhận` -> `Chuẩn bị hàng` -> `Đang giao` -> `Đã giao`),
 *    hoặc hộp thông báo đặc biệt nếu đơn hàng đã bị `Hủy` / `Hoàn tiền`.
 * 4. Hiển thị dòng thời gian (Timeline) toàn bộ các mốc chuyển trạng thái từ bảng `OrderStatusHistory`.
 */
@Composable
fun CustomerOrderStatusScreen(
    orderId: Long,
    viewModel: CustomerOrderViewModel,
    onBackClick: () -> Unit,
    onViewOrderDetail: ((Long) -> Unit)? = null
) {
    val statusState by viewModel.orderStatusState.collectAsState()

    LaunchedEffect(orderId) {
        viewModel.loadOrderStatus(orderId)
    }

    CustomerOrderStatusContent(
        statusState = statusState,
        onBackClick = onBackClick,
        onRefreshClick = { viewModel.loadOrderStatus(orderId) },
        onViewOrderDetail = onViewOrderDetail?.let { callback ->
            { callback(orderId) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerOrderStatusContent(
    statusState: UiState<OrderStatusDto>,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onViewOrderDetail: (() -> Unit)? = null
) {
    Scaffold(
        containerColor = OrderScreenBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Trạng thái đơn hàng",
                        fontWeight = FontWeight.Bold,
                        color = OrderTextPrimary
                    )
                },
                navigationIcon = {
                    SmartMartBackButton(onClick = onBackClick)
                },
                actions = {
                    TextButton(
                        onClick = onRefreshClick,
                        enabled = statusState !is UiState.Loading
                    ) {
                        Text(
                            text = "Cập nhật",
                            color = OrderBrandDarkGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (statusState) {
                is UiState.Idle,
                is UiState.Loading -> {
                    OrderLoadingView(message = "Đang kiểm tra trạng thái đơn hàng...")
                }

                is UiState.Error -> {
                    OrderErrorView(
                        errorMessage = statusState.message,
                        onRetryClick = onRefreshClick
                    )
                }

                is UiState.Success -> {
                    val data = statusState.data
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .testTag("customer_order_status_content"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Khối 1: Banner tóm tắt trạng thái hiện tại
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, OrderBorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = data.orderCode.ifBlank { "Đơn #${data.orderId}" },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OrderTextPrimary
                                    )
                                    OrderStatusBadge(status = data.orderStatus)
                                }

                                Text(
                                    text = OrderFormatters.getOrderStatusDescription(data.orderStatus),
                                    fontSize = 13.sp,
                                    color = OrderTextSecondary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thanh toán:",
                                        fontSize = 13.sp,
                                        color = OrderTextSecondary
                                    )
                                    PaymentStatusBadge(paymentStatus = data.paymentStatus)
                                }

                                if (onViewOrderDetail != null) {
                                    OutlinedButton(
                                        onClick = onViewOrderDetail,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "Xem chi tiết sản phẩm trong đơn",
                                            color = OrderBrandDarkGreen
                                        )
                                    }
                                }
                            }
                        }

                        // Khối 2: Thanh tiến trình 5 bước (Stepper)
                        OrderDetailSectionCard(title = "Tiến trình xử lý") {
                            OrderProgressStepper(orderStatus = data.orderStatus)
                        }

                        // Khối 3: Lịch sử chuyển đổi trạng thái chi tiết từ Backend
                        OrderDetailSectionCard(title = "Nhật ký cập nhật trạng thái") {
                            if (data.history.isEmpty()) {
                                Text(
                                    text = "Chưa có bản ghi lịch sử chuyển đổi trạng thái chi tiết.",
                                    fontSize = 13.sp,
                                    color = OrderTextSecondary
                                )
                            } else {
                                // Hiển thị mốc mới nhất lên đầu để người dùng dễ theo dõi
                                val sortedHistory = data.history.asReversed()
                                sortedHistory.forEachIndexed { index, item ->
                                    StatusHistoryTimelineRow(
                                        historyItem = item,
                                        isLatest = index == 0
                                    )
                                    if (index < sortedHistory.lastIndex) {
                                        HorizontalDivider(
                                            color = Color(0xFFF1F5F9),
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hiển thị các bước tiến trình đơn hàng từ lúc đặt đến khi giao thành công.
 * Nếu đơn hàng đã hủy hoặc hoàn tiền, hiển thị thông báo rõ ràng thay vì đánh dấu nhầm trên tiến trình giao.
 */
@Composable
private fun OrderProgressStepper(
    orderStatus: String
) {
    if (OrderFormatters.isCancelledOrRefunded(orderStatus)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFFEF2F2),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFFECACA))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Trạng thái kết thúc: ${OrderFormatters.getOrderStatusLabel(orderStatus)}",
                    fontWeight = FontWeight.Bold,
                    color = OrderDangerRed,
                    fontSize = 14.sp
                )
                Text(
                    text = OrderFormatters.getOrderStatusDescription(orderStatus),
                    color = Color(0xFF7F1D1D),
                    fontSize = 13.sp
                )
            }
        }
        return
    }

    val currentStepIndex = OrderFormatters.getTrackingStepIndex(orderStatus)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OrderFormatters.TRACKING_PIPELINE_STEPS.forEachIndexed { index, (_, stepLabel) ->
            val isCompleted = index < currentStepIndex
            val isCurrent = index == currentStepIndex

            val circleBg = when {
                isCompleted || isCurrent -> OrderBrandGreen
                else -> Color(0xFFE2E8F0)
            }
            val circleText = when {
                isCompleted -> "✓"
                else -> (index + 1).toString()
            }
            val labelColor = when {
                isCurrent -> OrderBrandDarkGreen
                isCompleted -> OrderTextPrimary
                else -> OrderTextSecondary
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(color = circleBg, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = circleText,
                        color = if (isCompleted || isCurrent) Color.White else OrderTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stepLabel,
                        fontSize = 14.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor
                    )
                    if (isCurrent) {
                        Text(
                            text = "Trạng thái hiện tại",
                            fontSize = 11.sp,
                            color = OrderBrandGreen
                        )
                    }
                }
            }
        }
    }
}

/**
 * Một dòng mốc thời gian trong nhật ký `OrderStatusHistory`.
 */
@Composable
private fun StatusHistoryTimelineRow(
    historyItem: OrderStatusHistoryItemDto,
    isLatest: Boolean
) {
    val transitionText = if (historyItem.oldStatus.isNullOrBlank()) {
        OrderFormatters.getOrderStatusLabel(historyItem.newStatus)
    } else {
        "${OrderFormatters.getOrderStatusLabel(historyItem.oldStatus)} → " +
            OrderFormatters.getOrderStatusLabel(historyItem.newStatus)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(10.dp)
                .background(
                    color = if (isLatest) OrderBrandGreen else Color(0xFFCBD5E1),
                    shape = CircleShape
                )
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = transitionText,
                fontSize = 14.sp,
                fontWeight = if (isLatest) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isLatest) OrderBrandDarkGreen else OrderTextPrimary
            )

            if (!historyItem.note.isNullOrBlank()) {
                Text(
                    text = historyItem.note,
                    fontSize = 13.sp,
                    color = OrderTextPrimary
                )
            }

            Text(
                text = OrderFormatters.formatDateTime(historyItem.changedAt),
                fontSize = 12.sp,
                color = OrderTextSecondary
            )
        }
    }
}
