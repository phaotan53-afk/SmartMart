package com.example.smartmart.feature.auth.domain

/**
 * Dữ liệu tạo tài khoản khách hàng (SWA-9).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String,
    val confirmPassword: String
)
