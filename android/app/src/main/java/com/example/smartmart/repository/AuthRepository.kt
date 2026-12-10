package com.example.smartmart.repository

import com.example.smartmart.service.AuthApiService

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.LoginRequest
import com.example.smartmart.model.LoginResponse
import com.example.smartmart.model.RegisterRequest
import com.example.smartmart.model.UserResponse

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