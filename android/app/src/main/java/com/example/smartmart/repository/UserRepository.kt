
package com.example.smartmart.repository

import com.example.smartmart.model.UserProfile
import com.example.smartmart.service.UserApiService

import com.example.smartmart.model.ApiResponse

class UserRepository(
    private val apiService: UserApiService
) {

    suspend fun getMyProfile(): ApiResponse<UserProfile> {
        return apiService.getMyProfile()
    }
}
