package com.smartmart.smartmart_backend.Dto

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
