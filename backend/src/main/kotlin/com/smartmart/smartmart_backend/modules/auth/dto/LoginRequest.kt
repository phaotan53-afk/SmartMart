package com.smartmart.smartmart_backend.modules.auth.dto

/**
 * Thông tin xác thực do khách hàng cung cấp (SWA-10).
 *
 * @author Y Kyly Mlô
 */
data class LoginRequest(val email: String = "", val password: String = "")
