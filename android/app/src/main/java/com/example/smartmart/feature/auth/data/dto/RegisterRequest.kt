package com.example.smartmart.feature.auth.data.dto

data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String
)