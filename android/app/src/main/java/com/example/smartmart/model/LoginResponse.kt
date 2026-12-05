package com.example.smartmart.model

data class LoginResponse(
    val token: String,
    val userId: Int,
    val fullName: String,
    val email: String,
    val role: String
)