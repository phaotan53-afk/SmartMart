package com.example.smartmart.feature.order.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.feature.order.domain.CustomerOrderDto
import com.example.smartmart.feature.order.domain.CustomerOrderGateway
import com.example.smartmart.feature.order.domain.OrderPageDto
import com.example.smartmart.feature.order.domain.OrderStatusDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Điều phối tải lịch sử, chi tiết và tiến trình đơn hàng (SWA-29, SWA-31, SWA-32).
 *
 * @author Lê Tuấn Thành
 */
class CustomerOrderViewModel(private val repository: CustomerOrderGateway) : ViewModel() {
    companion object {
        const val DEFAULT_PAGE_SIZE = 10
    }

    private val _orderHistoryState =
        MutableStateFlow<UiState<OrderPageDto<CustomerOrderDto>>>(UiState.Idle)
    val orderHistoryState: StateFlow<UiState<OrderPageDto<CustomerOrderDto>>> =
        _orderHistoryState.asStateFlow()

    // Bộ lọc trạng thái đang chọn trên màn hình lịch sử (null = Tất cả)
    private val _selectedStatusFilter = MutableStateFlow<String?>(null)
    val selectedStatusFilter: StateFlow<String?> = _selectedStatusFilter.asStateFlow()

    // Trang hiện tại đang xem (0-indexed theo chuẩn Spring Data Page)
    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _orderDetailState =
        MutableStateFlow<UiState<CustomerOrderDto>>(UiState.Idle)
    val orderDetailState: StateFlow<UiState<CustomerOrderDto>> =
        _orderDetailState.asStateFlow()

    private val _orderStatusState =
        MutableStateFlow<UiState<OrderStatusDto>>(UiState.Idle)
    val orderStatusState: StateFlow<UiState<OrderStatusDto>> =
        _orderStatusState.asStateFlow()

    /** Lấy lịch sử mua hàng theo trang và trạng thái (SWA-31). */

    /**
     * Tải danh sách lịch sử đơn hàng của khách hàng đang đăng nhập.
     * @param page Chỉ số trang (bắt đầu từ 0).
     * @param size Số đơn hàng mỗi trang.
     * @param status Mã trạng thái cần lọc (null để lấy tất cả).
     */
    fun loadOrderHistory(
        page: Int = _currentPage.value,
        size: Int = DEFAULT_PAGE_SIZE,
        status: String? = _selectedStatusFilter.value
    ) {
        if (page < 0) {
            _orderHistoryState.value = UiState.Error("Số trang không hợp lệ.")
            return
        }
        if (size !in 1..100) {
            _orderHistoryState.value = UiState.Error("Kích thước trang không hợp lệ.")
            return
        }
        if (!OrderFormatters.isValidStatusFilter(status)) {
            _orderHistoryState.value = UiState.Error("Bộ lọc trạng thái không hợp lệ.")
            return
        }

        val normalizedStatus = OrderFormatters.normalizeStatusFilter(status)
        _selectedStatusFilter.value = normalizedStatus
        _currentPage.value = page
        _orderHistoryState.value = UiState.Loading

        viewModelScope.launch {
            repository.getCustomerOrders(
                page = page,
                size = size,
                status = normalizedStatus
            ).fold(
                onSuccess = { pageData ->
                    _currentPage.value = pageData.currentPage
                    _orderHistoryState.value = UiState.Success(pageData)
                },
                onFailure = { error ->
                    _orderHistoryState.value = UiState.Error(
                        error.message ?: "Không thể tải lịch sử mua hàng."
                    )
                }
            )
        }
    }

    /**
     * Khi người dùng chọn chip lọc trạng thái khác (ví dụ "PENDING", "DELIVERED" hoặc null "Tất cả"):
     * Tự động đưa trang hiện tại về 0 và tải lại dữ liệu.
     */
    fun selectStatusFilter(status: String?) {
        loadOrderHistory(
            page = 0,
            size = DEFAULT_PAGE_SIZE,
            status = status
        )
    }

    /**
     * Chuyển sang trang kế tiếp nếu chưa ở trang cuối.
     */
    fun nextPage() {
        val currentState = _orderHistoryState.value
        if (currentState is UiState.Success) {
            val data = currentState.data
            if (!data.last && data.currentPage + 1 < data.totalPages) {
                loadOrderHistory(
                    page = data.currentPage + 1,
                    size = data.size.coerceIn(1, 100),
                    status = _selectedStatusFilter.value
                )
            }
        }
    }

    /**
     * Quay về trang trước nếu đang ở trang > 0.
     */
    fun previousPage() {
        val currentState = _orderHistoryState.value
        if (currentState is UiState.Success) {
            val data = currentState.data
            if (!data.first && data.currentPage > 0) {
                loadOrderHistory(
                    page = data.currentPage - 1,
                    size = data.size.coerceIn(1, 100),
                    status = _selectedStatusFilter.value
                )
            }
        }
    }

    /**
     * Làm mới lại đúng trang và bộ lọc lịch sử hiện tại.
     */
    fun refreshHistory() {
        loadOrderHistory(
            page = _currentPage.value,
            size = DEFAULT_PAGE_SIZE,
            status = _selectedStatusFilter.value
        )
    }

    /** Xem chi tiết đơn của khách (SWA-32). */

    /**
     * Tải đầy đủ thông tin sản phẩm, số lượng, đơn giá, địa chỉ và tổng tiền của đơn hàng [orderId].
     */
    fun loadOrderDetail(orderId: Long) {
        if (orderId <= 0L) {
            _orderDetailState.value = UiState.Error("Mã đơn hàng không hợp lệ.")
            return
        }

        _orderDetailState.value = UiState.Loading

        viewModelScope.launch {
            repository.getCustomerOrderDetail(orderId).fold(
                onSuccess = { detail ->
                    _orderDetailState.value = UiState.Success(detail)
                },
                onFailure = { error ->
                    _orderDetailState.value = UiState.Error(
                        error.message ?: "Không thể tải chi tiết đơn hàng."
                    )
                }
            )
        }
    }

    /** Theo dõi các lần chuyển trạng thái đơn (SWA-29). */

    /**
     * Truy vấn trạng thái hiện tại và danh sách các mốc chuyển đổi trạng thái của đơn hàng [orderId].
     */
    fun loadOrderStatus(orderId: Long) {
        if (orderId <= 0L) {
            _orderStatusState.value = UiState.Error("Mã đơn hàng không hợp lệ.")
            return
        }

        _orderStatusState.value = UiState.Loading

        viewModelScope.launch {
            repository.getCustomerOrderStatus(orderId).fold(
                onSuccess = { statusInfo ->
                    _orderStatusState.value = UiState.Success(statusInfo)
                },
                onFailure = { error ->
                    _orderStatusState.value = UiState.Error(
                        error.message ?: "Không thể tải trạng thái đơn hàng."
                    )
                }
            )
        }
    }

    fun resetDetailState() {
        _orderDetailState.value = UiState.Idle
    }

    fun resetStatusState() {
        _orderStatusState.value = UiState.Idle
    }
}
