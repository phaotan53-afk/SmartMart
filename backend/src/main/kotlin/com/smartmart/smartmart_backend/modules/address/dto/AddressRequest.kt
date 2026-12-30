package com.smartmart.smartmart_backend.modules.address.dto

/**
 * Dữ liệu khách hàng nhập khi thêm hoặc sửa địa chỉ.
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
