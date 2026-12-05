
package com.example.smartmart.service

import com.example.smartmart.model.UserProfile

import com.example.smartmart.model.ApiResponse
import retrofit2.http.GET

interface UserApiService {

    @GET("api/users/me")
    suspend fun getMyProfile(): ApiResponse<UserProfile>
}
