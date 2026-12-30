package com.example.smartmart.feature.auth.domain

/**
 * Thông tin xác thực khi đăng nhập (SWA-10).
 *
 * @author Phạm Hồng Phong
 */
data class LoginRequest(val email: String, val password: String)
