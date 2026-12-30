package com.example.smartmart.feature.admin.order.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.remember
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
import com.example.smartmart.feature.admin.order.domain.AdminOrderSummaryDto
import com.example.smartmart.feature.order.domain.OrderPageDto
import com.example.smartmart.feature.order.presentation.OrderBorderLight
import com.example.smartmart.feature.order.presentation.OrderBrandDarkGreen
import com.example.smartmart.feature.order.presentation.OrderBrandGreen
import com.example.smartmart.feature.order.presentation.OrderEmptyView
import com.example.smartmart.feature.order.presentation.OrderErrorView
import com.example.smartmart.feature.order.presentation.OrderLoadingView
import com.example.smartmart.feature.order.presentation.OrderPaginationBar
import com.example.smartmart.feature.order.presentation.OrderScreenBg
import com.example.smartmart.feature.order.presentation.OrderStatusBadge
import com.example.smartmart.feature.order.presentation.OrderTextPrimary
import com.example.smartmart.feature.order.presentation.OrderTextSecondary
import com.example.smartmart.feature.order.presentation.PaymentStatusBadge

/**
 * Lọc và phân trang danh sách đơn hàng toàn hệ thống (SWA-54).
 *
 * @author Lê Tuấn Thành
 */
@Composable
fun AdminOrderListScreen(
    viewModel: AdminOrderViewModel,
    onBackClick: () -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onAccountClick: (() -> Unit)? = null
) {
    val ordersState by viewModel.adminOrdersState.collectAsState()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsState()
    val searchKeyword by viewModel.searchKeyword.collectAsState()

    LaunchedEffect(Unit) {
        if (ordersState is UiState.Idle) {
            viewModel.loadAdminOrders(page = 0)
        }
    }

    AdminOrderListContent(
        ordersState = ordersState,
        selectedStatusFilter = selectedStatus,
        searchKeyword = searchKeyword,
        onBackClick = onBackClick,
        onRefreshClick = viewModel::refreshOrders,
        onFilterSelected = viewModel::selectStatusFilter,
        onSearchKeywordChange = viewModel::setSearchKeyword,
        onPreviousPage = viewModel::previousPage,
        onNextPage = viewModel::nextPage,
        onOpenOrderDetail = onOpenOrderDetail,
        onAccountClick = onAccountClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrderListContent(
    ordersState: UiState<OrderPageDto<AdminOrderSummaryDto>>,
    selectedStatusFilter: String?,
    searchKeyword: String,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onFilterSelected: (String?) -> Unit,
    onSearchKeywordChange: (String) -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onAccountClick: (() -> Unit)? = null
) {
    Scaffold(
        containerColor = OrderScreenBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Quản lý đơn hàng",
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = OrderTextPrimary
                        )
                        Text(
                            text = "Phân hệ Quản trị viên SmartMart",
                            fontSize = 11.sp,
                            color = OrderTextSecondary
                        )
                    }
                },
                navigationIcon = {
                    SmartMartBackButton(onClick = onBackClick)
                },
                actions = {
                    TextButton(
                        onClick = onRefreshClick,
                        enabled = ordersState !is UiState.Loading
                    ) {
                        Text(
                            text = "Làm mới",
                            color = OrderBrandDarkGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (onAccountClick != null) {
                        TextButton(onClick = onAccountClick) {
                            Text(
                                text = "Tài khoản",
                                color = OrderTextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Ô tìm kiếm nhanh mã đơn / tên khách / email khách
            OutlinedTextField(
                value = searchKeyword,
                onValueChange = onSearchKeywordChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                    .testTag("admin_order_search_input"),
                placeholder = {
                    Text("Tìm nhanh mã đơn, tên hoặc email khách hàng...")
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrderBrandGreen,
                    unfocusedBorderColor = OrderBorderLight,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            // Hàng chip lọc 7 trạng thái đơn hàng
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = OrderFormatters.ADMIN_STATUS_FILTERS,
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

            when (ordersState) {
                is UiState.Idle,
                is UiState.Loading -> {
                    OrderLoadingView(message = "Đang tải danh sách đơn hàng hệ thống...")
                }

                is UiState.Error -> {
                    OrderErrorView(
                        errorMessage = ordersState.message,
                        onRetryClick = onRefreshClick
                    )
                }

                is UiState.Success -> {
                    val pageData = ordersState.data
                    val displayedOrders = remember(pageData.content, searchKeyword) {
                        AdminOrderViewModel.filterOrdersByKeyword(
                            orders = pageData.content,
                            keyword = searchKeyword
                        )
                    }

                    if (pageData.content.isEmpty()) {
                        OrderEmptyView(
                            emoji = "\uD83D\uDCCB",
                            title = "Chưa có đơn hàng phù hợp",
                            subtitle = if (selectedStatusFilter == null) {
                                "Hệ thống hiện chưa ghi nhận đơn hàng nào."
                            } else {
                                "Không có đơn hàng nào ở trạng thái ${
                                    OrderFormatters.getOrderStatusLabel(selectedStatusFilter)
                                }."
                            },
                            actionLabel = if (selectedStatusFilter != null) "Xem tất cả" else null,
                            onActionClick = if (selectedStatusFilter != null) {
                                { onFilterSelected(null) }
                            } else {
                                null
                            }
                        )
                    } else if (displayedOrders.isEmpty()) {
                        OrderEmptyView(
                            emoji = "\uD83D\uDD0E",
                            title = "Không khớp từ khóa tìm kiếm",
                            subtitle = "Không tìm thấy đơn hàng khớp với \"$searchKeyword\" trong trang hiện tại.",
                            actionLabel = "Xóa từ khóa",
                            onActionClick = { onSearchKeywordChange("") }
                        )
                    } else {
                        val pendingOnPage = displayedOrders.count {
                            OrderFormatters.canAdminConfirm(it.orderStatus)
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("admin_order_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Thẻ thống kê nhanh giúp quản trị viên nắm bắt số lượng đơn chờ xử lý
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tổng: ${pageData.totalElements} đơn hàng",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OrderTextPrimary
                                    )
                                    if (pendingOnPage > 0) {
                                        Surface(
                                            color = Color(0xFFFEF3C7),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "$pendingOnPage đơn chờ xử lý trên trang này",
                                                color = Color(0xFFB45309),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(
                                                    horizontal = 10.dp,
                                                    vertical = 4.dp
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = displayedOrders,
                                key = { it.orderId }
                            ) { summary ->
                                AdminOrderSummaryCard(
                                    order = summary,
                                    onClick = { onOpenOrderDetail(summary.orderId) }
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
 * Thẻ tóm tắt từng đơn hàng trong danh sách Quản trị viên (SWA-54).
 */
@Composable
private fun AdminOrderSummaryCard(order: AdminOrderSummaryDto, onClick: () -> Unit) {
    val needsAction = OrderFormatters.canAdminConfirm(order.orderStatus)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("admin_order_card_${order.orderId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (needsAction) 1.5.dp else 1.dp,
            color = if (needsAction) Color(0xFFF59E0B) else OrderBorderLight
        )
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.orderCode.ifBlank { "Đơn #${order.orderId}" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = OrderTextPrimary
                    )
                    Text(
                        text = OrderFormatters.formatDateTime(order.createdAt),
                        fontSize = 12.sp,
                        color = OrderTextSecondary
                    )
                }

                OrderStatusBadge(status = order.orderStatus)
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Khách hàng: ${order.customerName}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OrderTextPrimary
                )
                Text(
                    text = order.customerEmail,
                    fontSize = 12.sp,
                    color = OrderTextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentStatusBadge(paymentStatus = order.paymentStatus)

                Text(
                    text = OrderFormatters.formatCurrency(order.totalAmount),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = OrderBrandGreen
                )
            }

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (needsAction) OrderBrandGreen else Color(0xFF334155)
                )
            ) {
                Text(
                    text = if (needsAction) {
                        "Xem chi tiết & Xử lý đơn"
                    } else {
                        "Xem chi tiết đơn hàng"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
