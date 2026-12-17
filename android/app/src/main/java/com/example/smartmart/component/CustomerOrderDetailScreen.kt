package com.example.smartmart.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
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
import com.example.smartmart.model.CustomerOrderDto
import com.example.smartmart.model.OrderItemDto
import com.example.smartmart.utils.OrderFormatters
import com.example.smartmart.utils.UiState
import com.example.smartmart.viewmodel.CustomerOrderViewModel

/**
 * Màn hình Chi tiết đơn hàng đã mua của Khách hàng (**User Story SWA-32**).
 *
 * Chức năng chính:
 * 1. Gọi API `GET /api/orders/{orderId}` thông qua [CustomerOrderViewModel].
 * 2. Hiển thị đầy đủ mã đơn hàng, thời gian đặt, trạng thái đơn, phương thức & trạng thái thanh toán.
 * 3. Hiển thị địa chỉ giao hàng, ghi chú của khách, danh sách từng sản phẩm (đơn giá, số lượng, thành tiền).
 * 4. Hiển thị bảng chi tiết tiền hàng (`Tạm tính`, `Giảm giá`, `Phí giao hàng`, `Tổng thanh toán`).
 * 5. Cho phép chuyển sang màn hình **Theo dõi tiến trình trạng thái** (**SWA-29**) chỉ với 1 chạm.
 */
@Composable
fun CustomerOrderDetailScreen(
    orderId: Long,
    viewModel: CustomerOrderViewModel,
    onBackClick: () -> Unit,
    onTrackOrderStatus: (Long) -> Unit
) {
    val detailState by viewModel.orderDetailState.collectAsState()

    LaunchedEffect(orderId) {
        viewModel.loadOrderDetail(orderId)
    }

    CustomerOrderDetailContent(
        detailState = detailState,
        onBackClick = onBackClick,
        onRetryClick = { viewModel.loadOrderDetail(orderId) },
        onTrackOrderStatus = { onTrackOrderStatus(orderId) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerOrderDetailContent(
    detailState: UiState<CustomerOrderDto>,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onTrackOrderStatus: () -> Unit
) {
    Scaffold(
        containerColor = OrderScreenBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Chi tiết đơn hàng",
                        fontWeight = FontWeight.Bold,
                        color = OrderTextPrimary
                    )
                },
                navigationIcon = {
                    SmartMartBackButton(onClick = onBackClick)
                },
                actions = {
                    TextButton(
                        onClick = onRetryClick,
                        enabled = detailState !is UiState.Loading
                    ) {
                        Text(
                            text = "Làm mới",
                            color = OrderBrandDarkGreen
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
            when (detailState) {
                is UiState.Idle,
                is UiState.Loading -> {
                    OrderLoadingView(message = "Đang tải thông tin chi tiết đơn hàng...")
                }

                is UiState.Error -> {
                    OrderErrorView(
                        errorMessage = detailState.message,
                        onRetryClick = onRetryClick
                    )
                }

                is UiState.Success -> {
                    val order = detailState.data
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .testTag("customer_order_detail_content"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Khối 1: Tổng quan mã đơn & nút chuyển sang màn hình Theo dõi trạng thái (SWA-29)
                        OrderDetailSectionCard(title = "Thông tin đơn hàng") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = order.orderCode.ifBlank { "Đơn #${order.orderId}" },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OrderTextPrimary
                                )
                                OrderStatusBadge(status = order.orderStatus)
                            }

                            OrderInfoKeyValueRow(
                                label = "Thời gian đặt",
                                value = OrderFormatters.formatDateTime(order.createdAt)
                            )
                            OrderInfoKeyValueRow(
                                label = "Phương thức thanh toán",
                                value = OrderFormatters.getPaymentMethodLabel(order.paymentMethod)
                            )
                            OrderInfoKeyValueRow(
                                label = "Trạng thái thanh toán",
                                value = OrderFormatters.getPaymentStatusLabel(order.paymentStatus)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = onTrackOrderStatus,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("btn_open_order_status"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OrderBrandGreen
                                )
                            ) {
                                Text(
                                    text = "Xem tiến trình & lịch sử trạng thái",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Khối 2: Địa chỉ nhận hàng & ghi chú
                        OrderDetailSectionCard(title = "Thông tin giao nhận") {
                            OrderInfoKeyValueRow(
                                label = "Địa chỉ giao hàng",
                                value = order.shippingAddress.ifBlank { "Chưa cập nhật địa chỉ" }
                            )
                            if (!order.customerNote.isNullOrBlank()) {
                                OrderInfoKeyValueRow(
                                    label = "Ghi chú đơn hàng",
                                    value = order.customerNote
                                )
                            }
                        }

                        // Khối 3: Danh sách sản phẩm trong đơn
                        OrderDetailSectionCard(
                            title = "Sản phẩm đã mua (${order.items.sumOf { it.quantity }})"
                        ) {
                            if (order.items.isEmpty()) {
                                Text(
                                    text = "Không có dữ liệu chi tiết sản phẩm.",
                                    color = OrderTextSecondary,
                                    fontSize = 13.sp
                                )
                            } else {
                                order.items.forEachIndexed { index, item ->
                                    OrderLineItemRow(item = item)
                                    if (index < order.items.lastIndex) {
                                        HorizontalDivider(color = Color(0xFFF1F5F9))
                                    }
                                }
                            }
                        }

                        // Khối 4: Bảng tổng hợp giá trị đơn hàng
                        OrderDetailSectionCard(title = "Chi tiết thanh toán") {
                            OrderMoneySummaryRow(
                                label = "Tạm tính tiền hàng",
                                amount = order.subtotal
                            )
                            OrderMoneySummaryRow(
                                label = "Giảm giá voucher",
                                amount = order.discountAmount,
                                isNegativeDiscount = true
                            )
                            OrderMoneySummaryRow(
                                label = "Phí giao hàng",
                                amount = order.shippingFee
                            )
                            HorizontalDivider(color = OrderBorderLight)
                            OrderMoneySummaryRow(
                                label = "Tổng thanh toán",
                                amount = order.totalAmount,
                                isHighlightTotal = true
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Thẻ khung chuẩn cho từng mục thông tin trên màn hình Chi tiết đơn hàng.
 */
@Composable
internal fun OrderDetailSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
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
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = OrderTextPrimary
            )
            content()
        }
    }
}

/**
 * Hiển thị một cặp Nhãn - Giá trị thông tin văn bản gọn gàng.
 */
@Composable
internal fun OrderInfoKeyValueRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = OrderTextSecondary
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = OrderTextPrimary
        )
    }
}

/**
 * Hiển thị từng dòng sản phẩm (biểu tượng minh họa, tên sản phẩm, đơn giá x số lượng, thành tiền).
 * Dùng chung được cho cả màn hình Chi tiết của Khách hàng (SWA-32) và Quản trị viên (SWA-55).
 */
@Composable
internal fun OrderLineItemRow(
    item: OrderItemDto
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    color = getProductIconBackground(item.productName),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = getProductEmoji(item.productName),
                fontSize = 22.sp
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.productName,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = OrderTextPrimary
            )
            Text(
                text = "${OrderFormatters.formatCurrency(item.unitPrice)} × ${item.quantity}",
                fontSize = 12.sp,
                color = OrderTextSecondary
            )
        }

        Text(
            text = OrderFormatters.formatCurrency(item.lineTotal),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = OrderTextPrimary
        )
    }
}
