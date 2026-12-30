package com.example.smartmart.feature.auth.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.auth.domain.AuthGateway
import com.example.smartmart.feature.auth.domain.LoginRequest
import com.example.smartmart.feature.auth.domain.LoginResponse
import com.example.smartmart.feature.auth.domain.RegisterRequest
import com.example.smartmart.feature.auth.domain.UserResponse

/**
 * Gửi thông tin xác thực và chuyển kết quả về màn hình tài khoản (SWA-9, SWA-10, SWA-11).
 *
 * @author Phạm Hồng Phong
 */
class AuthRepository(private val authApiService: AuthApiService) : AuthGateway {
    override suspend fun register(request: RegisterRequest): ApiResponse<UserResponse> =
        authApiService.register(request)

    override suspend fun login(request: LoginRequest): ApiResponse<LoginResponse> = authApiService.login(request)

    override suspend fun logout(): ApiResponse<Any> = authApiService.logout()
}
