package com.example.smartmart.feature.admin.order.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.feature.admin.order.domain.AdminOrderDetailDto
import com.example.smartmart.feature.admin.order.domain.AdminOrderGateway
import com.example.smartmart.feature.admin.order.domain.AdminOrderSummaryDto
import com.example.smartmart.feature.order.domain.OrderPageDto
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Cập nhật danh sách và chi tiết sau khi xử lý đơn (SWA-54, SWA-55, SWA-56, SWA-57).
 *
 * @author Lê Tuấn Thành
 */
class AdminOrderViewModel(private val repository: AdminOrderGateway) : ViewModel() {
    companion object {
        const val DEFAULT_PAGE_SIZE = 10

        /**
         * Lọc nhanh danh sách đơn hàng đã tải trên trang hiện tại theo mã đơn, tên khách hoặc email khách.
         */
        fun filterOrdersByKeyword(orders: List<AdminOrderSummaryDto>, keyword: String): List<AdminOrderSummaryDto> {
            val cleanKeyword = keyword.trim().lowercase(Locale.ROOT)
            if (cleanKeyword.isEmpty()) {
                return orders
            }
            return orders.filter { order ->
                order.orderCode.lowercase(Locale.ROOT).contains(cleanKeyword) ||
                    order.customerName.lowercase(Locale.ROOT).contains(cleanKeyword) ||
                    order.customerEmail.lowercase(Locale.ROOT).contains(cleanKeyword)
            }
        }
    }

    private val _adminOrdersState =
        MutableStateFlow<UiState<OrderPageDto<AdminOrderSummaryDto>>>(UiState.Idle)
    val adminOrdersState: StateFlow<UiState<OrderPageDto<AdminOrderSummaryDto>>> =
        _adminOrdersState.asStateFlow()

    // Trạng thái đang lọc (null = Tất cả)
    private val _selectedStatusFilter = MutableStateFlow<String?>(null)
    val selectedStatusFilter: StateFlow<String?> = _selectedStatusFilter.asStateFlow()

    // Từ khóa tìm kiếm nhanh theo mã đơn / tên / email khách trên trang hiện tại
    private val _searchKeyword = MutableStateFlow("")
    val searchKeyword: StateFlow<String> = _searchKeyword.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _adminOrderDetailState =
        MutableStateFlow<UiState<AdminOrderDetailDto>>(UiState.Idle)
    val adminOrderDetailState: StateFlow<UiState<AdminOrderDetailDto>> =
        _adminOrderDetailState.asStateFlow()

    private val _orderActionState =
        MutableStateFlow<UiState<String>>(UiState.Idle)
    val orderActionState: StateFlow<UiState<String>> =
        _orderActionState.asStateFlow()

    /** Tải danh sách đơn quản trị theo trang và trạng thái (SWA-54). */
    fun loadAdminOrders(
        page: Int = _currentPage.value,
        size: Int = DEFAULT_PAGE_SIZE,
        status: String? = _selectedStatusFilter.value
    ) {
        if (page < 0) {
            _adminOrdersState.value = UiState.Error("Số trang không hợp lệ.")
            return
        }
        if (size !in 1..100) {
            _adminOrdersState.value = UiState.Error("Kích thước trang phải từ 1 đến 100.")
            return
        }
        if (!OrderFormatters.isValidStatusFilter(status)) {
            _adminOrdersState.value = UiState.Error("Trạng thái đơn hàng không hợp lệ.")
            return
        }

        val normalizedStatus = OrderFormatters.normalizeStatusFilter(status)
        _selectedStatusFilter.value = normalizedStatus
        _currentPage.value = page
        _adminOrdersState.value = UiState.Loading

        viewModelScope.launch {
            repository.getAdminOrders(
                page = page,
                size = size,
                status = normalizedStatus
            ).fold(
                onSuccess = { pageData ->
                    _currentPage.value = pageData.currentPage
                    _adminOrdersState.value = UiState.Success(pageData)
                },
                onFailure = { error ->
                    _adminOrdersState.value = UiState.Error(
                        error.message ?: "Không thể tải danh sách đơn hàng quản trị."
                    )
                }
            )
        }
    }

    fun selectStatusFilter(status: String?) {
        loadAdminOrders(
            page = 0,
            size = DEFAULT_PAGE_SIZE,
            status = status
        )
    }

    fun setSearchKeyword(keyword: String) {
        _searchKeyword.value = keyword
    }

    fun nextPage() {
        val currentState = _adminOrdersState.value
        if (currentState is UiState.Success) {
            val data = currentState.data
            if (!data.last && data.currentPage + 1 < data.totalPages) {
                loadAdminOrders(
                    page = data.currentPage + 1,
                    size = data.size.coerceIn(1, 100),
                    status = _selectedStatusFilter.value
                )
            }
        }
    }

    fun previousPage() {
        val currentState = _adminOrdersState.value
        if (currentState is UiState.Success) {
            val data = currentState.data
            if (!data.first && data.currentPage > 0) {
                loadAdminOrders(
                    page = data.currentPage - 1,
                    size = data.size.coerceIn(1, 100),
                    status = _selectedStatusFilter.value
                )
            }
        }
    }

    fun refreshOrders() {
        loadAdminOrders(
            page = _currentPage.value,
            size = DEFAULT_PAGE_SIZE,
            status = _selectedStatusFilter.value
        )
    }

    /** Lấy chi tiết đơn cần xử lý (SWA-55). */
    fun loadAdminOrderDetail(orderId: Long) {
        if (orderId <= 0L) {
            _adminOrderDetailState.value = UiState.Error("Mã đơn hàng không hợp lệ.")
            return
        }

        // Xóa thông báo thao tác cũ và chuyển sang Loading đồng bộ khi mở đơn hàng mới
        _orderActionState.value = UiState.Idle
        _adminOrderDetailState.value = UiState.Loading

        viewModelScope.launch {
            repository.getAdminOrderDetail(orderId).fold(
                onSuccess = { detail ->
                    _adminOrderDetailState.value = UiState.Success(detail)
                },
                onFailure = { error ->
                    _adminOrderDetailState.value = UiState.Error(
                        error.message ?: "Không thể tải chi tiết đơn hàng."
                    )
                }
            )
        }
    }

    /** Xác nhận đơn đang chờ (SWA-56). */
    fun confirmOrder(orderId: Long) {
        // Chặn gọi trùng đồng bộ ngay trên luồng gọi khi hệ thống đang xử lý
        if (_orderActionState.value is UiState.Loading) {
            return
        }
        if (orderId <= 0L) {
            _orderActionState.value = UiState.Error("Mã đơn hàng không hợp lệ.")
            return
        }

        // Kiểm tra điều kiện trạng thái tại ViewModel nếu đã tải chi tiết đơn hàng
        val loadedDetail = (_adminOrderDetailState.value as? UiState.Success)?.data
        if (loadedDetail != null &&
            loadedDetail.orderId == orderId &&
            !OrderFormatters.canAdminConfirm(loadedDetail.orderStatus)
        ) {
            _orderActionState.value = UiState.Error(
                "Chỉ đơn hàng đang chờ xác nhận (PENDING) mới được xác nhận."
            )
            return
        }

        _orderActionState.value = UiState.Loading

        viewModelScope.launch {
            repository.confirmOrder(orderId).fold(
                onSuccess = { result ->
                    _adminOrderDetailState.value = UiState.Success(result.order)
                    _orderActionState.value = UiState.Success(result.message)
                    syncUpdatedOrderIntoLoadedPage(result.order)
                },
                onFailure = { error ->
                    _orderActionState.value = UiState.Error(
                        error.message ?: "Không thể xác nhận đơn hàng."
                    )
                }
            )
        }
    }

    /** Hủy đơn đang chờ và hoàn kho (SWA-57). */
    fun cancelOrder(orderId: Long) {
        if (_orderActionState.value is UiState.Loading) {
            return
        }
        if (orderId <= 0L) {
            _orderActionState.value = UiState.Error("Mã đơn hàng không hợp lệ.")
            return
        }

        val loadedDetail = (_adminOrderDetailState.value as? UiState.Success)?.data
        if (loadedDetail != null &&
            loadedDetail.orderId == orderId &&
            !OrderFormatters.canAdminCancel(loadedDetail.orderStatus)
        ) {
            _orderActionState.value = UiState.Error(
                "Chỉ đơn hàng đang chờ xác nhận (PENDING) mới được hủy và hoàn kho."
            )
            return
        }

        _orderActionState.value = UiState.Loading

        viewModelScope.launch {
            repository.cancelOrder(orderId).fold(
                onSuccess = { result ->
                    _adminOrderDetailState.value = UiState.Success(result.order)
                    _orderActionState.value = UiState.Success(result.message)
                    syncUpdatedOrderIntoLoadedPage(result.order)
                },
                onFailure = { error ->
                    _orderActionState.value = UiState.Error(
                        error.message ?: "Không thể hủy đơn hàng."
                    )
                }
            )
        }
    }

    /**
     * Đồng bộ trạng thái mới của đơn hàng vào danh sách đã tải bên ngoài:
     * - Nếu đang lọc theo một trạng thái cụ thể (ví dụ đang lọc `PENDING`), đơn vừa chuyển sang `CONFIRMED`
     *   hoặc `CANCELLED` sẽ không còn thuộc nhóm `PENDING` nữa nên được loại khỏi trang hiện tại.
     * - Nếu đang xem "Tất cả", cập nhật trực tiếp `orderStatus` và `paymentStatus` của dòng đó.
     */
    private fun syncUpdatedOrderIntoLoadedPage(updated: AdminOrderDetailDto) {
        val currentListState = _adminOrdersState.value
        if (currentListState !is UiState.Success) {
            return
        }

        val pageData = currentListState.data
        val activeFilter = _selectedStatusFilter.value

        val updatedItems = if (
            activeFilter != null &&
            !updated.orderStatus.equals(activeFilter, ignoreCase = true)
        ) {
            pageData.content.filterNot { it.orderId == updated.orderId }
        } else {
            pageData.content.map { item ->
                if (item.orderId == updated.orderId) {
                    item.copy(
                        orderStatus = updated.orderStatus,
                        paymentStatus = updated.paymentStatus,
                        totalAmount = updated.totalAmount
                    )
                } else {
                    item
                }
            }
        }

        val removedCount = (pageData.content.size - updatedItems.size).coerceAtLeast(0)
        val newTotalElements = (pageData.totalElements - removedCount).coerceAtLeast(0L)

        _adminOrdersState.value = UiState.Success(
            pageData.copy(
                content = updatedItems,
                totalElements = newTotalElements,
                empty = updatedItems.isEmpty()
            )
        )
    }

    fun clearActionMessage() {
        if (_orderActionState.value !is UiState.Loading) {
            _orderActionState.value = UiState.Idle
        }
    }

    fun resetDetailState() {
        _adminOrderDetailState.value = UiState.Idle
        _orderActionState.value = UiState.Idle
    }
}
