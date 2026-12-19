package com.example.smartmart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.model.CustomerOrderDto
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.model.OrderStatusDto
import com.example.smartmart.repository.CustomerOrderGateway
import com.example.smartmart.utils.OrderFormatters
import com.example.smartmart.utils.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý toàn bộ trạng thái và logic nghiệp vụ cho Nhóm B (Khách hàng theo dõi đơn hàng):
 * - **SWA-31**: Xem lịch sử mua hàng có phân trang và lọc theo trạng thái đơn.
 * - **SWA-32**: Xem chi tiết đơn hàng đã mua (sản phẩm, số lượng, địa chỉ, tổng tiền).
 * - **SWA-29**: Xem trạng thái đơn hàng hiện tại kèm dòng thời gian (Timeline) lịch sử xử lý.
 *
 * Ghi chú kiến trúc MVVM cho người mới:
 * - Composable UI chỉ quan sát (`collectAsState`) các biến [StateFlow] bên dưới và gửi sự kiện (nhấn nút, chuyển trang).
 * - Trạng thái `UiState.Loading` được đặt đồng bộ ngay trước khi mở `viewModelScope.launch` để giao diện
 *   phản hồi tức thì và tránh khoảng trễ điều phối coroutine.
 */
class CustomerOrderViewModel(
    private val repository: CustomerOrderGateway
) : ViewModel() {

    companion object {
        const val DEFAULT_PAGE_SIZE = 10
    }

    // 1. Trạng thái danh sách lịch sử mua hàng (SWA-31)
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

    // 2. Trạng thái chi tiết một đơn hàng đã mua (SWA-32)
    private val _orderDetailState =
        MutableStateFlow<UiState<CustomerOrderDto>>(UiState.Idle)
    val orderDetailState: StateFlow<UiState<CustomerOrderDto>> =
        _orderDetailState.asStateFlow()

    // 3. Trạng thái theo dõi tiến trình đơn hàng (SWA-29)
    private val _orderStatusState =
        MutableStateFlow<UiState<OrderStatusDto>>(UiState.Idle)
    val orderStatusState: StateFlow<UiState<OrderStatusDto>> =
        _orderStatusState.asStateFlow()

    // =========================================================================
    // SWA-31: XEM LỊCH SỬ MUA HÀNG (PHÂN TRANG & LỌC TRẠNG THÁI)
    // =========================================================================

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
        // Kiểm tra đầu vào tại ViewModel trước khi gọi Repository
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

    // =========================================================================
    // SWA-32: XEM CHI TIẾT ĐƠN HÀNG ĐÃ MUA
    // =========================================================================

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

    // =========================================================================
    // SWA-29: XEM TRẠNG THÁI ĐƠN HÀNG VÀ LỊCH SỬ TIẾN TRÌNH
    // =========================================================================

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
