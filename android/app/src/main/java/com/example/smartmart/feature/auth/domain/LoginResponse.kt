package com.example.smartmart.feature.auth.domain

/**
 * Mã phiên và thông tin tài khoản sau khi đăng nhập (SWA-10).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class LoginResponse(val token: String, val userId: Long, val fullName: String, val email: String, val role: String)
