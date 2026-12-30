package com.smartmart.smartmart_backend.modules.auth.dto

/**
 * Dữ liệu đăng ký, bao gồm xác nhận mật khẩu (SWA-9).
 *
 * @author Y Kyly Mlô
 */
data class RegisterRequest(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = ""
)
