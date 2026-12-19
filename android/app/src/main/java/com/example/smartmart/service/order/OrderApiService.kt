package com.example.smartmart.service.order

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.CustomerOrderDto
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.model.OrderStatusDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Giao diện Retrofit kết nối các REST API theo dõi đơn hàng của Khách hàng (Nhóm B).
 *
 * Đối chiếu trực tiếp với `OrderController.kt` phía Backend (Ykly Mlô):
 * - Base path: `/api/orders` (Yêu cầu JWT Token có quyền `ROLE_CUSTOMER`, được gắn tự động bởi `AuthInterceptor`).
 * - SWA-31: `GET /api/orders?page=0&size=10&status=...` -> Lịch sử mua hàng có phân trang & lọc.
 * - SWA-32: `GET /api/orders/{orderId}` -> Chi tiết đơn hàng đã mua.
 * - SWA-29: `GET /api/orders/{orderId}/status` -> Trạng thái hiện tại & lịch sử chuyển trạng thái.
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
    suspend fun getCustomerOrderDetail(
        @Path("orderId") orderId: Long
    ): Response<ApiResponse<CustomerOrderDto>>

    /**
     * SWA-29: Truy vấn trạng thái đơn hàng hiện tại kèm danh sách mốc thời gian lịch sử trạng thái.
     */
    @GET("api/orders/{orderId}/status")
    suspend fun getCustomerOrderStatus(
        @Path("orderId") orderId: Long
    ): Response<ApiResponse<OrderStatusDto>>
}
