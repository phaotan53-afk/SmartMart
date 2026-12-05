package com.example.smartmart.feature.auth.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.auth.data.dto.LoginRequest
import com.example.smartmart.feature.auth.data.dto.LoginResponse
import com.example.smartmart.feature.auth.data.dto.RegisterRequest
import com.example.smartmart.feature.auth.data.dto.UserResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): ApiResponse<UserResponse>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): ApiResponse<LoginResponse>

    @POST("api/auth/logout")
    suspend fun logout(): ApiResponse<Any>
}