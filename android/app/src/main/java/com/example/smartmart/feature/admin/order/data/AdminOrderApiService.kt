package com.example.smartmart.feature.admin.order.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.admin.order.domain.AdminOrderDetailDto
import com.example.smartmart.feature.admin.order.domain.AdminOrderSummaryDto
import com.example.smartmart.feature.order.domain.OrderPageDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Khai báo yêu cầu xem, xác nhận và hủy đơn hàng (SWA-54, SWA-55, SWA-56, SWA-57).
 *
 * @author Lê Tuấn Thành
 */
interface AdminOrderApiService {
    /**
     * SWA-54: Lấy danh sách đơn hàng phục vụ quản trị, hỗ trợ lọc theo trạng thái và phân trang.
     */
    @GET("api/admin/orders")
    suspend fun getAdminOrders(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
        @Query("status") status: String? = null
    ): Response<ApiResponse<OrderPageDto<AdminOrderSummaryDto>>>

    /**
     * SWA-55: Xem đầy đủ thông tin khách hàng, địa chỉ người nhận, danh sách sản phẩm và thanh toán của đơn hàng.
     */
    @GET("api/admin/orders/{orderId}")
    suspend fun getAdminOrderDetail(@Path("orderId") orderId: Long): Response<ApiResponse<AdminOrderDetailDto>>

    /**
     * SWA-56: Xác nhận đơn hàng đang ở trạng thái PENDING chuyển sang CONFIRMED.
     */
    @POST("api/admin/orders/{orderId}/confirm")
    suspend fun confirmOrder(@Path("orderId") orderId: Long): Response<ApiResponse<AdminOrderDetailDto>>

    /**
     * SWA-57: Hủy đơn hàng đang ở trạng thái PENDING, chuyển sang CANCELLED và hoàn trả tồn kho.
     */
    @POST("api/admin/orders/{orderId}/cancel")
    suspend fun cancelOrder(@Path("orderId") orderId: Long): Response<ApiResponse<AdminOrderDetailDto>>
}
