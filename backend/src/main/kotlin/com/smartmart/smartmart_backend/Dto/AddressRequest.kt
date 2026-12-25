package com.smartmart.smartmart_backend.Dto

data class AddressRequest(
    val recipientName: String,
    val phone: String,
    val addressLine: String,
    val ward: String? = null,
    val district: String,
    val province: String,
    val isDefault: Boolean = false
)
