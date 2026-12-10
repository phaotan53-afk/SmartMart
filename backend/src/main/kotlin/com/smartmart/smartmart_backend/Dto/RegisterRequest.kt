package com.smartmart.smartmart_backend.Dto

data class RegisterRequest(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = ""
)
