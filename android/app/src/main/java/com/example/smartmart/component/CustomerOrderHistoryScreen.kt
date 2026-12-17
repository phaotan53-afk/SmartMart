package com.example.smartmart.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.model.CustomerOrderDto
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.utils.OrderFormatters
import com.example.smartmart.utils.UiState
import com.example.smartmart.viewmodel.CustomerOrderViewModel

/**
 * Màn hình Lịch sử mua hàng của Khách hàng (**User Story SWA-31**).
 *
 * Chức năng chính:
 * 1. Tự động gọi API `GET /api/orders` lấy danh sách đơn hàng đã mua của tài khoản hiện tại.
 * 2. Hỗ trợ lọc nhanh theo từng trạng thái đơn hàng (`Tất cả`, `Chờ xác nhận`, `Đã xác nhận`, `Đang giao`, `Đã giao`, `Đã hủy`).
 * 3. Hỗ trợ phân trang (`Trước` / `Tiếp`) và làm mới danh sách.
 * 4. Từ mỗi thẻ đơn hàng, khách có thể nhấn **"Chi tiết đơn"** (sang SWA-32) hoặc **"Theo dõi trạng thái"** (sang SWA-29).
 */
@Composable
fun CustomerOrderHistoryScreen(
    viewModel: CustomerOrderViewModel,
    onBackClick: () -> Unit,
    onViewOrderDetail: (Long) -> Unit,
    onTrackOrderStatus: (Long) -> Unit,
    onContinueShopping: () -> Unit = onBackClick,
    bottomBar: (@Composable () -> Unit)? = null
) {
    val historyState by viewModel.orderHistoryState.collectAsState()
    val selectedFilter by viewModel.selectedStatusFilter.collectAsState()

    // Tự động tải trang đầu tiên khi mở màn hình nếu chưa tải dữ liệu
    LaunchedEffect(Unit) {
        if (historyState is UiState.Idle) {
            viewModel.loadOrderHistory(page = 0)
        }
    }

    CustomerOrderHistoryContent(
        historyState = historyState,
        selectedStatusFilter = selectedFilter,
        onBackClick = onBackClick,
        onRefreshClick = viewModel::refreshHistory,
        onFilterSelected = viewModel::selectStatusFilter,
        onPreviousPage = viewModel::previousPage,
        onNextPage = viewModel::nextPage,
        onViewOrderDetail = onViewOrderDetail,
        onTrackOrderStatus = onTrackOrderStatus,
        onContinueShopping = onContinueShopping,
        bottomBar = bottomBar
    )
}

/**
 * Composable thuần hiển thị (Stateless UI) cho màn hình Lịch sử mua hàng (SWA-31).
 * Không chứa logic gọi mạng, dễ dàng truyền dữ liệu giả lập khi Preview hoặc UI Test.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerOrderHistoryContent(
    historyState: UiState<OrderPageDto<CustomerOrderDto>>,
    selectedStatusFilter: String?,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onFilterSelected: (String?) -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onViewOrderDetail: (Long) -> Unit,
    onTrackOrderStatus: (Long) -> Unit,
    onContinueShopping: () -> Unit = onBackClick,
    bottomBar: (@Composable () -> Unit)? = null
) {
    Scaffold(
        containerColor = OrderScreenBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Lịch sử mua hàng",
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
                        enabled = historyState !is UiState.Loading
                    ) {
                        Text(
                            text = "Làm mới",
                            color = OrderBrandDarkGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            bottomBar?.invoke()
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Thanh chip lọc trạng thái đơn hàng
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = OrderFormatters.CUSTOMER_STATUS_FILTERS,
                    key = { it.apiCode ?: "ALL" }
                ) { option ->
                    val isSelected = selectedStatusFilter == option.apiCode
                    FilterChip(
                        selected = isSelected,
                        onClick = { onFilterSelected(option.apiCode) },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrderBrandGreen,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = OrderTextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = OrderBorderLight,
                            selectedBorderColor = OrderBrandGreen
                        )
                    )
                }
            }

            // Nội dung chính theo 4 trạng thái chuẩn của UiState
            when (historyState) {
                is UiState.Idle,
                is UiState.Loading -> {
                    OrderLoadingView(message = "Đang tải danh sách đơn hàng của bạn...")
                }

                is UiState.Error -> {
                    OrderErrorView(
                        errorMessage = historyState.message,
                        onRetryClick = onRefreshClick
                    )
                }

                is UiState.Success -> {
                    val pageData = historyState.data
                    if (pageData.content.isEmpty()) {
                        OrderEmptyView(
                            emoji = "🛍️",
                            title = if (selectedStatusFilter == null) {
                                "Bạn chưa có đơn hàng nào"
                            } else {
                                "Không có đơn hàng ở trạng thái này"
                            },
                            subtitle = if (selectedStatusFilter == null) {
                                "Hãy khám phá sản phẩm tươi ngon tại SmartMart và đặt đơn đầu tiên nhé!"
                            } else {
                                "Thử chọn mục \"Tất cả\" để xem toàn bộ lịch sử mua hàng của bạn."
                            },
                            actionLabel = if (selectedStatusFilter == null) {
                                "Mua sắm ngay"
                            } else {
                                "Xem tất cả đơn"
                            },
                            onActionClick = {
                                if (selectedStatusFilter == null) {
                                    onContinueShopping()
                                } else {
                                    onFilterSelected(null)
                                }
                            }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("customer_order_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "Tổng cộng ${pageData.totalElements} đơn hàng",
                                    fontSize = 13.sp,
                                    color = OrderTextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            items(
                                items = pageData.content,
                                key = { it.orderId }
                            ) { order ->
                                CustomerOrderCard(
                                    order = order,
                                    onViewDetail = { onViewOrderDetail(order.orderId) },
                                    onTrackStatus = { onTrackOrderStatus(order.orderId) }
                                )
                            }

                            item {
                                OrderPaginationBar(
                                    currentPage = pageData.currentPage,
                                    totalPages = pageData.totalPages,
                                    isFirst = pageData.first,
                                    isLast = pageData.last,
                                    onPreviousClick = onPreviousPage,
                                    onNextClick = onNextPage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Thẻ tóm tắt từng đơn hàng trong màn hình Lịch sử mua hàng (SWA-31).
 */
@Composable
private fun CustomerOrderCard(
    order: CustomerOrderDto,
    onViewDetail: () -> Unit,
    onTrackStatus: () -> Unit
) {
    val totalQuantity = order.items.sumOf { it.quantity }
    val firstProductPreview = when {
        order.items.isEmpty() -> "Nhấn xem chi tiết để kiểm tra danh sách sản phẩm"
        order.items.size == 1 -> "${order.items.first().productName} (x${order.items.first().quantity})"
        else -> "${order.items.first().productName} và ${order.items.size - 1} sản phẩm khác"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetail)
            .testTag("customer_order_card_${order.orderId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, OrderBorderLight)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hàng 1: Mã đơn hàng + Nhãn trạng thái
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.orderCode.ifBlank { "Đơn #${order.orderId}" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = OrderTextPrimary
                    )
                    Text(
                        text = "Đặt lúc: ${OrderFormatters.formatDateTime(order.createdAt)}",
                        fontSize = 12.sp,
                        color = OrderTextSecondary
                    )
                }

                OrderStatusBadge(status = order.orderStatus)
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Hàng 2: Tóm tắt sản phẩm & trạng thái thanh toán
            Text(
                text = firstProductPreview,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = OrderTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentStatusBadge(paymentStatus = order.paymentStatus)

                Column(horizontalAlignment = Alignment.End) {
                    if (totalQuantity > 0) {
                        Text(
                            text = "$totalQuantity sản phẩm",
                            fontSize = 11.sp,
                            color = OrderTextSecondary
                        )
                    }
                    Text(
                        text = OrderFormatters.formatCurrency(order.totalAmount),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = OrderBrandGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Hàng 3: Hai nút thao tác rõ ràng (SWA-29 & SWA-32)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTrackStatus,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Theo dõi đơn",
                        fontSize = 13.sp,
                        color = OrderBrandDarkGreen
                    )
                }

                Button(
                    onClick = onViewDetail,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrderBrandGreen)
                ) {
                    Text(
                        text = "Xem chi tiết",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
