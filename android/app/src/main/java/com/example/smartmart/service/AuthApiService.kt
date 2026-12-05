package com.example.smartmart.service

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.LoginRequest
import com.example.smartmart.model.LoginResponse
import com.example.smartmart.model.RegisterRequest
import com.example.smartmart.model.UserResponse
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