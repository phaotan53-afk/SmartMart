package com.smartmart.smartmart_backend.Dto

data class LoginResponse(
    val token: String,
    val userId: Long,
    val fullName: String,
    val email: String,
    val role: String
)
