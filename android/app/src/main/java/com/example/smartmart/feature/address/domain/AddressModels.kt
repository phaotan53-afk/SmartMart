package com.example.smartmart.feature.address.domain

/**
 * Thông tin người nhận và địa chỉ giao hàng (SWA-24).
 *
 * @author Nguyễn Tấn Phao
 */
data class AddressRequest(
    val recipientName: String,
    val phone: String,
    val addressLine: String,
    val ward: String? = null,
    val district: String,
    val province: String,
    val isDefault: Boolean = false
)

data class AddressResponse(
    val addressId: Long,
    val recipientName: String,
    val phone: String,
    val addressLine: String,
    val ward: String? = null,
    val district: String,
    val province: String,
    val fullAddress: String,
    val isDefault: Boolean
)
