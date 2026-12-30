package com.example.smartmart.feature.auth.domain

import com.example.smartmart.core.network.ApiResponse

/**
 * Đăng ký tài khoản và quản lý phiên người dùng (SWA-9, SWA-10, SWA-11).
 *
 * @author Phạm Hồng Phong
 */
interface AuthGateway {
    suspend fun register(request: RegisterRequest): ApiResponse<UserResponse>

    suspend fun login(request: LoginRequest): ApiResponse<LoginResponse>

    suspend fun logout(): ApiResponse<Any>
}
