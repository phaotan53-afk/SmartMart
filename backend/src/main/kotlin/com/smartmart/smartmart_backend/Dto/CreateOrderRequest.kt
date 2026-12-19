package com.smartmart.smartmart_backend.Dto

data class CreateOrderRequest(
    val shippingAddressId: Long,
    val paymentMethod: String = "COD",
    val voucherId: Long? = null,
    val voucherCode: String? = null,
    val note: String? = null
)
