package com.example.smartmart.feature.auth.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.auth.domain.LoginRequest
import com.example.smartmart.feature.auth.domain.LoginResponse
import com.example.smartmart.feature.auth.domain.RegisterRequest
import com.example.smartmart.feature.auth.domain.UserResponse
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Khai báo các yêu cầu đăng ký, đăng nhập và đăng xuất (SWA-9, SWA-10, SWA-11).
 *
 * @author Phạm Hồng Phong
 */
interface AuthApiService {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<UserResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginResponse>

    @POST("api/auth/logout")
    suspend fun logout(): ApiResponse<Any>
}
