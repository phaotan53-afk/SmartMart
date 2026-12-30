package com.example.smartmart.feature.order.domain

/**
 * Đọc lịch sử, chi tiết và trạng thái đơn hàng của khách (SWA-29, SWA-31, SWA-32).
 *
 * @author Lê Tuấn Thành
 */
interface CustomerOrderGateway {
    suspend fun getCustomerOrders(
        page: Int = 0,
        size: Int = 10,
        status: String? = null
    ): Result<OrderPageDto<CustomerOrderDto>>

    suspend fun getCustomerOrderDetail(orderId: Long): Result<CustomerOrderDto>

    suspend fun getCustomerOrderStatus(orderId: Long): Result<OrderStatusDto>
}
