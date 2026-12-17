package com.example.smartmart.service.order

import com.example.smartmart.model.AdminOrderDetailDto
import com.example.smartmart.model.AdminOrderSummaryDto
import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.OrderPageDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Giao diện Retrofit kết nối các REST API quản lý và xử lý đơn hàng dành cho Quản trị viên (Nhóm C).
 *
 * Đối chiếu trực tiếp với `AdminOrderController.kt` phía Backend (Nhân):
 * - Base path: `/api/admin/orders` (Yêu cầu JWT Token có quyền `ROLE_ADMIN` trong `SecurityConfig`).
 * - SWA-54: `GET /api/admin/orders?page=0&size=10&status=...` -> Danh sách đơn hàng toàn hệ thống.
 * - SWA-55: `GET /api/admin/orders/{orderId}` -> Chi tiết đơn hàng cần xử lý.
 * - SWA-56: `POST /api/admin/orders/{orderId}/confirm` -> Xác nhận đơn hàng (PENDING -> CONFIRMED).
 * - SWA-57: `POST /api/admin/orders/{orderId}/cancel` -> Hủy đơn hàng & hoàn trả tồn kho (PENDING -> CANCELLED).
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
    suspend fun getAdminOrderDetail(
        @Path("orderId") orderId: Long
    ): Response<ApiResponse<AdminOrderDetailDto>>

    /**
     * SWA-56: Xác nhận đơn hàng đang ở trạng thái PENDING chuyển sang CONFIRMED.
     */
    @POST("api/admin/orders/{orderId}/confirm")
    suspend fun confirmOrder(
        @Path("orderId") orderId: Long
    ): Response<ApiResponse<AdminOrderDetailDto>>

    /**
     * SWA-57: Hủy đơn hàng đang ở trạng thái PENDING, chuyển sang CANCELLED và hoàn trả tồn kho.
     */
    @POST("api/admin/orders/{orderId}/cancel")
    suspend fun cancelOrder(
        @Path("orderId") orderId: Long
    ): Response<ApiResponse<AdminOrderDetailDto>>
}
