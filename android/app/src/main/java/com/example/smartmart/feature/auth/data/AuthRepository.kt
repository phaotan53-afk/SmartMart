package com.example.smartmart.feature.auth.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.auth.data.dto.LoginRequest
import com.example.smartmart.feature.auth.data.dto.LoginResponse
import com.example.smartmart.feature.auth.data.dto.RegisterRequest
import com.example.smartmart.feature.auth.data.dto.UserResponse

class AuthRepository(
    private val authApiService: AuthApiService
) {

    suspend fun register(
        request: RegisterRequest
    ): ApiResponse<UserResponse> {
        return authApiService.register(request)
    }

    suspend fun login(
        request: LoginRequest
    ): ApiResponse<LoginResponse> {
        return authApiService.login(request)
    }

    suspend fun logout(): ApiResponse<Any> {
        return authApiService.logout()
    }
}