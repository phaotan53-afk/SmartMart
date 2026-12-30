package com.smartmart.smartmart_backend.modules.auth.dto

/**
 * Mã truy cập và thông tin tài khoản sau khi đăng nhập (SWA-10).
 *
 * @author Y Kyly Mlô
 */
data class LoginResponse(val token: String, val userId: Long, val fullName: String, val email: String, val role: String)
