package com.smartmart.smartmart_backend.modules.order.dto

/**
 * Thông tin giao hàng, thanh toán và mã giảm giá khi đặt đơn (SWA-24).
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
data class CreateOrderRequest(
    val shippingAddressId: Long,
    val paymentMethod: String = "COD",
    val voucherId: Long? = null,
    val voucherCode: String? = null,
    val note: String? = null
)
