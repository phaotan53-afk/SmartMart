package com.smartmart.smartmart_backend.modules.user.dto

/**
 * Hồ sơ trả về cho ứng dụng, không bao gồm mật khẩu (SWA-13).
 *
 * @author Y Kyly Mlô
 */
data class UserResponse(val userId: Long, val fullName: String, val email: String, val phone: String, val role: String)
