package com.example.smartmart.feature.checkout.domain

import java.math.BigDecimal

/**
 * Yêu cầu và kết quả áp dụng voucher khi tạo đơn (SWA-24, SWA-71, SWA-72).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class VoucherRequest(val code: String)

data class VoucherValidationResponse(val valid: Boolean = false, val message: String? = null)

data class VoucherQuoteResponse(
    val code: String? = null,
    val subtotal: BigDecimal? = null,
    val discount: BigDecimal? = null,
    val total: BigDecimal? = null
)

/**
 * Gửi mã địa chỉ đã lưu để máy chủ tra cứu người nhận (SWA-24).
 * Tên, số điện thoại và địa chỉ chỉ phục vụ kiểm tra dữ liệu trên thiết bị.
 */
data class CreateOrderRequest(
    @Transient
    val recipientName: String = "",

    @Transient
    val phone: String = "",

    @Transient
    val address: String = "",

    val note: String = "",
    val voucherCode: String? = null,
    val shippingAddressId: Long = 0L,
    val paymentMethod: String = "COD",
    val voucherId: Long? = null
)

data class CreateOrderResponse(
    val orderId: Long? = null,
    val orderCode: String? = null,
    val orderStatus: String? = null,
    val paymentStatus: String? = null,
    val paymentMethod: String? = null,
    val subtotal: BigDecimal? = null,
    val discountAmount: BigDecimal? = null,
    val shippingFee: BigDecimal? = null,
    val totalAmount: BigDecimal? = null,
    val shippingAddress: String? = null,
    val customerNote: String? = null,
    val createdAt: String? = null
)
