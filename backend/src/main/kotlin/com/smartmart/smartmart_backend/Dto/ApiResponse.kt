package com.smartmart.smartmart_backend.Dto

data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)