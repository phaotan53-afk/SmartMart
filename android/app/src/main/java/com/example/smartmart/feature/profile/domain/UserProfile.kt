package com.example.smartmart.feature.profile.domain

/**
 * Hồ sơ của tài khoản đang đăng nhập (SWA-13).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class UserProfile(val userId: Long, val fullName: String, val email: String, val phone: String, val role: String)
