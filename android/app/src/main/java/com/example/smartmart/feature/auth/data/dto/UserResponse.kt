package com.example.smartmart.feature.auth.data.dto

data class UserResponse(
    val userId: Int,
    val fullName: String,
    val email: String,
    val phone: String,
    val role: String
)