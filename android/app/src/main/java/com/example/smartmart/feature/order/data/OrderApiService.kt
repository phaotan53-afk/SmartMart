package com.example.smartmart.feature.order.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.order.domain.CustomerOrderDto
import com.example.smartmart.feature.order.domain.OrderPageDto
import com.example.smartmart.feature.order.domain.OrderStatusDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Khai báo yêu cầu truy vấn đơn hàng của khách (SWA-29, SWA-31, SWA-32).
 *
 * @author Lê Tuấn Thành
 */
interface OrderApiService {
    /**
     * SWA-31: Lấy danh sách đơn hàng của tài khoản khách hàng đang đăng nhập.
     * @param page Chỉ số trang bắt đầu từ 0.
     * @param size Số lượng đơn hàng tối đa trên mỗi trang (mặc định 10).
     * @param status Mã trạng thái cần lọc (tùy chọn, truyền null để lấy tất cả).
     */
    @GET("api/orders")
    suspend fun getCustomerOrders(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
        @Query("status") status: String? = null
    ): Response<ApiResponse<OrderPageDto<CustomerOrderDto>>>

    /**
     * SWA-32: Lấy thông tin chi tiết của một đơn hàng theo mã định danh [orderId].
     * Backend sẽ tự kiểm tra đơn hàng có thuộc về khách hàng đang đăng nhập hay không.
     */
    @GET("api/orders/{orderId}")
    suspend fun getCustomerOrderDetail(@Path("orderId") orderId: Long): Response<ApiResponse<CustomerOrderDto>>

    /**
     * SWA-29: Truy vấn trạng thái đơn hàng hiện tại kèm danh sách mốc thời gian lịch sử trạng thái.
     */
    @GET("api/orders/{orderId}/status")
    suspend fun getCustomerOrderStatus(@Path("orderId") orderId: Long): Response<ApiResponse<OrderStatusDto>>
}
