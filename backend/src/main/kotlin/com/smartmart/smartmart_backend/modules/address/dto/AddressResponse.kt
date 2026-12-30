package com.smartmart.smartmart_backend.modules.address.dto

/**
 * Thông tin địa chỉ nhận hàng của khách hàng.
 *
 * @author Nguyễn Tấn Phao
 */
data class AddressResponse(
    val addressId: Long,
    val recipientName: String,
    val phone: String,
    val addressLine: String,
    val ward: String?,
    val district: String,
    val province: String,
    val fullAddress: String,
    val isDefault: Boolean
)
