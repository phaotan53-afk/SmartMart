package com.example.smartmart.feature.admin.order.domain

import com.example.smartmart.feature.order.domain.OrderPageDto

/**
 * Truy vấn và xử lý đơn hàng của toàn hệ thống (SWA-54, SWA-55, SWA-56, SWA-57).
 *
 * @author Lê Tuấn Thành
 */
data class AdminOrderMutationResult(val order: AdminOrderDetailDto, val message: String)

/**
 * Cổng giao tiếp trừu tượng (Gateway Interface) cho nhóm chức năng Quản lý đơn hàng phía Quản trị (Nhóm C).
 */
interface AdminOrderGateway {
    suspend fun getAdminOrders(
        page: Int = 0,
        size: Int = 10,
        status: String? = null
    ): Result<OrderPageDto<AdminOrderSummaryDto>>

    suspend fun getAdminOrderDetail(orderId: Long): Result<AdminOrderDetailDto>

    suspend fun confirmOrder(orderId: Long): Result<AdminOrderMutationResult>

    suspend fun cancelOrder(orderId: Long): Result<AdminOrderMutationResult>
}
