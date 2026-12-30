package com.example.smartmart.feature.auth.domain

/**
 * Thông tin tài khoản vừa đăng ký (SWA-9).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class UserResponse(val userId: Long, val fullName: String, val email: String, val phone: String, val role: String)
