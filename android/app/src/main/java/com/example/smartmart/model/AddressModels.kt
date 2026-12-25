package com.example.smartmart.model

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
