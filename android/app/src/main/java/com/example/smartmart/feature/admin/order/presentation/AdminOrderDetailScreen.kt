package com.example.smartmart.feature.admin.order.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.core.designsystem.component.SmartMartBackButton
import com.example.smartmart.feature.admin.order.domain.AdminOrderDetailDto
import com.example.smartmart.feature.order.presentation.OrderBorderLight
import com.example.smartmart.feature.order.presentation.OrderBrandDarkGreen
import com.example.smartmart.feature.order.presentation.OrderBrandGreen
import com.example.smartmart.feature.order.presentation.OrderDangerRed
import com.example.smartmart.feature.order.presentation.OrderDetailSectionCard
import com.example.smartmart.feature.order.presentation.OrderErrorView
import com.example.smartmart.feature.order.presentation.OrderInfoKeyValueRow
import com.example.smartmart.feature.order.presentation.OrderLineItemRow
import com.example.smartmart.feature.order.presentation.OrderLoadingView
import com.example.smartmart.feature.order.presentation.OrderMoneySummaryRow
import com.example.smartmart.feature.order.presentation.OrderScreenBg
import com.example.smartmart.feature.order.presentation.OrderStatusBadge
import com.example.smartmart.feature.order.presentation.OrderTextPrimary
import com.example.smartmart.feature.order.presentation.OrderTextSecondary

/**
 * Xem chi tiết, xác nhận hoặc hủy đơn theo trạng thái (SWA-55, SWA-56, SWA-57).
 *
 * @author Lê Tuấn Thành
 */
@Composable
fun AdminOrderDetailScreen(orderId: Long, viewModel: AdminOrderViewModel, onBackClick: () -> Unit) {
    val detailState by viewModel.adminOrderDetailState.collectAsState()
    val actionState by viewModel.orderActionState.collectAsState()

    LaunchedEffect(orderId) {
        viewModel.loadAdminOrderDetail(orderId)
    }

    AdminOrderDetailContent(
        detailState = detailState,
        actionState = actionState,
        onBackClick = onBackClick,
        onRetryLoad = { viewModel.loadAdminOrderDetail(orderId) },
        onConfirmOrder = { viewModel.confirmOrder(orderId) },
        onCancelOrder = { viewModel.cancelOrder(orderId) },
        onDismissActionNotice = viewModel::clearActionMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrderDetailContent(
    detailState: UiState<AdminOrderDetailDto>,
    actionState: UiState<String>,
    onBackClick: () -> Unit,
    onRetryLoad: () -> Unit,
    onConfirmOrder: () -> Unit,
    onCancelOrder: () -> Unit,
    onDismissActionNotice: () -> Unit = {}
) {
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    val isActionRunning = actionState is UiState.Loading
    val loadedOrder = (detailState as? UiState.Success)?.data

    Scaffold(
        containerColor = OrderScreenBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Xử lý đơn hàng",
                        fontWeight = FontWeight.Bold,
                        color = OrderTextPrimary
                    )
                },
                navigationIcon = {
                    if (!isActionRunning) {
                        SmartMartBackButton(onClick = onBackClick)
                    }
                },
                actions = {
                    TextButton(
                        onClick = onRetryLoad,
                        enabled = !isActionRunning && detailState !is UiState.Loading
                    ) {
                        Text(
                            text = "Làm mới",
                            color = OrderBrandDarkGreen
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            // Thanh thao tác Quản trị chỉ hiển thị khi đã tải xong chi tiết đơn hàng
            if (loadedOrder != null) {
                AdminOrderActionBottomBar(
                    order = loadedOrder,
                    isActionRunning = isActionRunning,
                    onRequestConfirm = { showConfirmDialog = true },
                    onRequestCancel = { showCancelDialog = true }
                )
            }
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
                    OrderLoadingView(message = "Đang tải chi tiết đơn hàng cần xử lý...")
                }

                is UiState.Error -> {
                    OrderErrorView(
                        errorMessage = detailState.message,
                        onRetryClick = onRetryLoad
                    )
                }

                is UiState.Success -> {
                    val order = detailState.data

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .testTag("admin_order_detail_content"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Khối thông báo kết quả sau khi thực hiện Xác nhận (SWA-56) hoặc Hủy (SWA-57)
                        when (actionState) {
                            is UiState.Success -> {
                                ActionFeedbackBanner(
                                    message = actionState.data,
                                    isError = false,
                                    onDismiss = onDismissActionNotice
                                )
                            }

                            is UiState.Error -> {
                                ActionFeedbackBanner(
                                    message = actionState.message,
                                    isError = true,
                                    onDismiss = onDismissActionNotice
                                )
                            }

                            else -> Unit
                        }

                        OrderDetailSectionCard(title = "Tổng quan đơn hàng") {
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
                                label = "Mã định danh hệ thống",
                                value = "#${order.orderId}"
                            )
                            OrderInfoKeyValueRow(
                                label = "Thời gian tạo đơn",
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
                        }

                        OrderDetailSectionCard(title = "Tài khoản khách hàng") {
                            OrderInfoKeyValueRow(
                                label = "Họ và tên khách hàng",
                                value = "${order.customerName} (ID #${order.customerId})"
                            )
                            OrderInfoKeyValueRow(
                                label = "Email đăng ký",
                                value = order.customerEmail
                            )
                            OrderInfoKeyValueRow(
                                label = "Số điện thoại tài khoản",
                                value = order.customerPhone?.takeIf { it.isNotBlank() }
                                    ?: "Chưa cập nhật"
                            )
                        }

                        OrderDetailSectionCard(title = "Thông tin người nhận & giao hàng") {
                            OrderInfoKeyValueRow(
                                label = "Người nhận hàng",
                                value = order.recipientName.ifBlank { order.customerName }
                            )
                            OrderInfoKeyValueRow(
                                label = "Số điện thoại nhận hàng",
                                value = order.recipientPhone.ifBlank {
                                    order.customerPhone.orEmpty().ifBlank { "Chưa cập nhật" }
                                }
                            )
                            OrderInfoKeyValueRow(
                                label = "Địa chỉ giao hàng",
                                value = order.shippingAddress.ifBlank { "Chưa cập nhật" }
                            )
                            if (!order.customerNote.isNullOrBlank()) {
                                OrderInfoKeyValueRow(
                                    label = "Ghi chú từ khách hàng",
                                    value = order.customerNote
                                )
                            }
                        }

                        OrderDetailSectionCard(
                            title = "Danh sách sản phẩm (${order.items.sumOf { it.quantity }})"
                        ) {
                            if (order.items.isEmpty()) {
                                Text(
                                    text = "Đơn hàng không có sản phẩm nào.",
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

                        OrderDetailSectionCard(title = "Chi tiết giá trị đơn hàng") {
                            if (order.voucherId != null) {
                                OrderInfoKeyValueRow(
                                    label = "Mã Voucher áp dụng (VoucherID)",
                                    value = "#${order.voucherId}"
                                )
                            }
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
                                label = "Phí vận chuyển",
                                amount = order.shippingFee
                            )
                            HorizontalDivider(color = OrderBorderLight)
                            OrderMoneySummaryRow(
                                label = "Tổng giá trị thanh toán",
                                amount = order.totalAmount,
                                isHighlightTotal = true
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog && loadedOrder != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(
                    text = "Xác nhận đơn hàng",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Bạn có chắc chắn muốn xác nhận đơn hàng " +
                        "${loadedOrder.orderCode} của khách hàng ${loadedOrder.customerName}?\n\n" +
                        "Trạng thái đơn sẽ chuyển sang Đã xác nhận (CONFIRMED) để kho chuẩn bị hàng."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onConfirmOrder()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrderBrandGreen),
                    modifier = Modifier.testTag("dialog_confirm_order_yes")
                ) {
                    Text("Xác nhận đơn")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }

    if (showCancelDialog && loadedOrder != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = {
                Text(
                    text = "Xác nhận hủy đơn hàng",
                    fontWeight = FontWeight.Bold,
                    color = OrderDangerRed
                )
            },
            text = {
                Text(
                    text = "Bạn có chắc chắn muốn hủy đơn hàng ${loadedOrder.orderCode}?\n\n" +
                        "Lưu ý nghiệp vụ: Hệ thống sẽ chuyển đơn sang trạng thái Đã hủy (CANCELLED) " +
                        "và tự động hoàn trả lại số lượng tồn kho cho toàn bộ sản phẩm trong đơn."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        onCancelOrder()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrderDangerRed),
                    modifier = Modifier.testTag("dialog_cancel_order_yes")
                ) {
                    Text("Đồng ý hủy đơn")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Quay lại")
                }
            }
        )
    }
}

/**
 * Thanh nút hành động cố định dưới đáy màn hình Quản trị (SWA-56 & SWA-57).
 * Chỉ bật hai nút Xác nhận và Hủy khi đơn đang ở trạng thái `PENDING`.
 */
@Composable
private fun AdminOrderActionBottomBar(
    order: AdminOrderDetailDto,
    isActionRunning: Boolean,
    onRequestConfirm: () -> Unit,
    onRequestCancel: () -> Unit
) {
    val canConfirm = OrderFormatters.canAdminConfirm(order.orderStatus)
    val canCancel = OrderFormatters.canAdminCancel(order.orderStatus)

    Surface(
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isActionRunning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = OrderBrandGreen,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Đang xử lý cập nhật đơn hàng...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = OrderTextPrimary
                    )
                }
            } else if (canConfirm || canCancel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestCancel,
                        enabled = canCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_admin_cancel_order"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OrderDangerRed)
                    ) {
                        Text(
                            text = "Hủy đơn hàng",
                            color = OrderDangerRed,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onRequestConfirm,
                        enabled = canConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_admin_confirm_order"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrderBrandGreen)
                    ) {
                        Text(
                            text = "Xác nhận đơn",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text(
                    text = "Đơn hàng hiện ở trạng thái \"${
                        OrderFormatters.getOrderStatusLabel(order.orderStatus)
                    }\" nên đã khóa thao tác xác nhận và hủy.",
                    fontSize = 12.sp,
                    color = OrderTextSecondary
                )
            }
        }
    }
}

/**
 * Thẻ thông báo kết quả xử lý (Thành công màu xanh lá / Thất bại màu đỏ) ngay đầu màn hình.
 */
@Composable
private fun ActionFeedbackBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    val bgColor = if (isError) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
    val borderColor = if (isError) Color(0xFFFECACA) else Color(0xFFA7F3D0)
    val textColor = if (isError) Color(0xFFB91C1C) else Color(0xFF065F46)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isError) "admin_action_error_banner" else "admin_action_success_banner"),
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Ẩn",
                    color = textColor,
                    fontSize = 12.sp
                )
            }
        }
    }
}
